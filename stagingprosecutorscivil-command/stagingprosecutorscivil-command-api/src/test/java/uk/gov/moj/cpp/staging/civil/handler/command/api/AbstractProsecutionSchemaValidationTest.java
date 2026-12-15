package uk.gov.moj.cpp.staging.civil.handler.command.api;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static uk.gov.moj.cpp.staging.civil.handler.command.api.SchemaTestConstants.VALID_CHARGE_PROSECUTION_REQUEST;
import static uk.gov.moj.cpp.staging.civil.handler.command.api.SchemaTestConstants.VALID_INDIVIDUAL_DEFENDANT_REQUEST;
import static uk.gov.moj.cpp.staging.civil.handler.command.api.SchemaTestConstants.VALID_MULTI_DEFENDANT_REQUEST;
import static uk.gov.moj.cpp.staging.civil.handler.command.api.SchemaTestConstants.VALID_MULTI_OFFENCE_REQUEST;
import static uk.gov.moj.cpp.staging.civil.handler.command.api.SchemaTestConstants.VALID_MULTI_PROSECUTION_CASE_REQUEST;
import static uk.gov.moj.cpp.staging.civil.handler.command.api.SchemaTestConstants.VALID_ORGANISATION_DEFENDANT_REQUEST;
import static uk.gov.moj.cpp.staging.civil.handler.command.api.SchemaTestConstants.VALID_YOUTH_INDIVIDUAL_PARENT_GUARDIAN_REQUEST;
import static uk.gov.moj.cpp.staging.civil.handler.command.api.SchemaTestConstants.VALID_YOUTH_ORGANISATION_PARENT_GUARDIAN_REQUEST;

import java.util.List;
import java.util.stream.Stream;

import org.everit.json.schema.Schema;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Common schema validation tests shared by both charge-prosecution and summons-prosecution.
 * Both schemas share the same properties and constraints, with one exception: hearingDetails
 * is mandatory for summons but optional for charge-prosecution (see SummonsProsecutionSchemaValidationTest
 * for the summons-only hearingDetails-required case). Concrete subclasses supply only the schema
 * under test and the valid request fixture.
 */
abstract class AbstractProsecutionSchemaValidationTest extends SchemaValidationTestUtils {

    private static final String PROSECUTION_CASE     = "prosecutionCases[0]";
    private static final String DEFENDANT      = PROSECUTION_CASE    + ".defendants[0]";
    private static final String INDIVIDUAL = DEFENDANT     + ".individual";
    private static final String NAME_DETAILS       = INDIVIDUAL + ".nameDetails";
    private static final String DEFENDANT_DETAILS    = DEFENDANT     + ".defendantDetails";
    private static final String OFFENCE  = DEFENDANT     + ".offences[0]";
    private static final String OFFENCE_DETAILS = OFFENCE + ".offenceDetails";

    private static final String PARENT_GUARDIAN = INDIVIDUAL + ".parentGuardian";
    private static final String PG_INDIVIDUAL   = PARENT_GUARDIAN + ".individual";
    private static final String PG_NAME_DETAILS = PG_INDIVIDUAL  + ".nameDetails";

    protected Schema schema;

    abstract Schema loadSchema();

    @BeforeEach
    void initSchema() {
        schema = loadSchema();
    }

    private static JsonRequestBuilder base() {
        return JsonRequestBuilder.from(VALID_CHARGE_PROSECUTION_REQUEST);
    }

    private static JsonRequestBuilder baseOrg() {
        return JsonRequestBuilder.from(VALID_ORGANISATION_DEFENDANT_REQUEST);
    }

    private static JsonRequestBuilder baseMultiDefendant() {
        return JsonRequestBuilder.from(VALID_MULTI_DEFENDANT_REQUEST);
    }

    private static JsonRequestBuilder baseMultiOffence() {
        return JsonRequestBuilder.from(VALID_MULTI_OFFENCE_REQUEST);
    }

    private static JsonRequestBuilder baseMultiProsecutionCase() {
        return JsonRequestBuilder.from(VALID_MULTI_PROSECUTION_CASE_REQUEST);
    }

    private static JsonRequestBuilder baseYouthIndividualParentGuardian() {
        return JsonRequestBuilder.from(VALID_YOUTH_INDIVIDUAL_PARENT_GUARDIAN_REQUEST);
    }


    @Test
    @DisplayName("Valid individual defendant — conditional mandatory fields forename, surname and gender present and valid")
    void testValidIndividualDefendantRequest() {
        assertDoesNotThrow(() -> schema.validate(loadJson(VALID_INDIVIDUAL_DEFENDANT_REQUEST)));
    }

    @Test
    @DisplayName("Valid organisation defendant — conditional mandatory field organisationName present and valid")
    void testValidOrganisationDefendantRequest() {
        assertDoesNotThrow(() -> schema.validate(loadJson(VALID_ORGANISATION_DEFENDANT_REQUEST)));
    }

    @Test
    @DisplayName("Valid youth defendant — individual parent/guardian with address present and valid")
    void testValidYouthIndividualParentGuardianRequest() {
        assertDoesNotThrow(() -> schema.validate(loadJson(VALID_YOUTH_INDIVIDUAL_PARENT_GUARDIAN_REQUEST)));
    }

    @Test
    @DisplayName("Valid youth defendant — organisation parent/guardian (e.g. local authority) with address present and valid")
    void testValidYouthOrganisationParentGuardianRequest() {
        assertDoesNotThrow(() -> schema.validate(loadJson(VALID_YOUTH_ORGANISATION_PARENT_GUARDIAN_REQUEST)));
    }

    @DisplayName("observedEthnicity boundary values 0 and 6 are accepted for the defendant and the parent/guardian")
    @ParameterizedTest(name = "observedEthnicity {0}")
    @ValueSource(ints = {0, 6})
    void testObservedEthnicityBoundaryValuesAreAccepted(final int observedEthnicity) {
        assertNoViolationOn(schema, base().set(observedEthnicity, INDIVIDUAL + ".observedEthnicity").build(), "observedEthnicity");
        assertNoViolationOn(schema, baseYouthIndividualParentGuardian()
                .set(observedEthnicity, PG_INDIVIDUAL + ".observedEthnicity").build(), "observedEthnicity");
    }

    @DisplayName("individual: self-defined ethnicity code of up to 2 characters is accepted")
    @ParameterizedTest(name = "ethnicity {0}")
    @ValueSource(strings = {"W", "W1", "NS"})
    void testIndividualEthnicityUpToTwoCharactersIsAccepted(final String ethnicity) {
        assertNoViolationOn(schema, base().set(ethnicity, INDIVIDUAL + ".ethnicity").build(), "ethnicity");
    }

    @Test
    @DisplayName("parentGuardian individual: selfDefinedEthnicity of 2 characters is accepted")
    void testParentGuardianSelfDefinedEthnicityOfTwoCharactersIsAccepted() {
        assertNoViolationOn(schema, baseYouthIndividualParentGuardian()
                .set("W1", PG_INDIVIDUAL + ".selfDefinedEthnicity").build(), "selfDefinedEthnicity");
    }

    @DisplayName("paymentReference A37: alphanumeric values up to 37 characters are accepted")
    @ParameterizedTest(name = "paymentReference {0}")
    @ValueSource(strings = {"A", "PAYREF123", "pay2022001", "PAY1234567890123456789012345678901234"})
    void testPaymentReferenceA37ValuesAreAccepted(final String paymentReference) {
        assertNoViolationOn(schema, base().set(paymentReference, PROSECUTION_CASE + ".paymentReference").build(), "paymentReference");
    }

    @Test
    @DisplayName("Valid request with multiple defendants — schema places no upper bound on defendants array")
    void testValidMultipleDefendantsRequest() {
        assertDoesNotThrow(() -> schema.validate(loadJson(VALID_MULTI_DEFENDANT_REQUEST)));
    }

    @Test
    @DisplayName("Valid request with multiple offences per defendant — schema places no upper bound on offences array")
    void testValidMultipleOffencesRequest() {
        assertDoesNotThrow(() -> schema.validate(loadJson(VALID_MULTI_OFFENCE_REQUEST)));
    }

    @Test
    @DisplayName("Valid request with multiple prosecution cases — schema places no upper bound on prosecutionCases array")
    void testValidMultipleProsecutionCasesRequest() {
        assertDoesNotThrow(() -> schema.validate(loadJson(VALID_MULTI_PROSECUTION_CASE_REQUEST)));
    }


    @DisplayName("Prosecution Request Field — Negative Scenarios")
    @ParameterizedTest(name = "{0}")
    @MethodSource("prosecutionRequestFieldScenarios")
    void testProsecutionRequestFieldViolations(String description, JSONObject request, List<String> expectedFragments) {
        assertViolations(schema, description, request, expectedFragments);
    }

    @DisplayName("Prosecution Case Level — Negative Scenarios")
    @ParameterizedTest(name = "{0}")
    @MethodSource("prosecutionCaseLevelScenarios")
    void testProsecutionCaseLevelViolations(String description, JSONObject request, List<String> expectedFragments) {
        assertViolations(schema, description, request, expectedFragments);
    }


    @DisplayName("Hearing Details Level — Negative Scenarios")
    @ParameterizedTest(name = "{0}")
    @MethodSource("hearingDetailsScenarios")
    void testHearingDetailsViolations(String description, JSONObject request, List<String> expectedFragments) {
        assertViolations(schema, description, request, expectedFragments);
    }


    @DisplayName("Defendant Structure — Negative Scenarios")
    @ParameterizedTest(name = "{0}")
    @MethodSource("defendantStructureScenarios")
    void testDefendantStructureViolations(String description, JSONObject request, List<String> expectedFragments) {
        assertViolations(schema, description, request, expectedFragments);
    }


    @DisplayName("Individual Defendant — Negative Scenarios")
    @ParameterizedTest(name = "{0}")
    @MethodSource("individualDefendantScenarios")
    void testIndividualDefendantViolations(String description, JSONObject request, List<String> expectedFragments) {
        assertViolations(schema, description, request, expectedFragments);
    }


    @DisplayName("Organisation Defendant — Negative Scenarios")
    @ParameterizedTest(name = "{0}")
    @MethodSource("organisationDefendantScenarios")
    void testOrganisationDefendantViolations(String description, JSONObject request, List<String> expectedFragments) {
        assertViolations(schema, description, request, expectedFragments);
    }


    @DisplayName("Parent/Guardian — Negative Scenarios")
    @ParameterizedTest(name = "{0}")
    @MethodSource("parentGuardianScenarios")
    void testParentGuardianViolations(String description, JSONObject request, List<String> expectedFragments) {
        assertViolations(schema, description, request, expectedFragments);
    }


    @DisplayName("Defendant Details — Negative Scenarios")
    @ParameterizedTest(name = "{0}")
    @MethodSource("defendantDetailsScenarios")
    void testDefendantDetailsViolations(String description, JSONObject request, List<String> expectedFragments) {
        assertViolations(schema, description, request, expectedFragments);
    }


    @DisplayName("Offence Level — Negative Scenarios")
    @ParameterizedTest(name = "{0}")
    @MethodSource("offenceLevelScenarios")
    void testOffenceLevelViolations(String description, JSONObject request, List<String> expectedFragments) {
        assertViolations(schema, description, request, expectedFragments);
    }


    @DisplayName("Offence Details Level — Negative Scenarios")
    @ParameterizedTest(name = "{0}")
    @MethodSource("offenceDetailsScenarios")
    void testOffenceDetailsViolations(String description, JSONObject request, List<String> expectedFragments) {
        assertViolations(schema, description, request, expectedFragments);
    }

    static Stream<Arguments> prosecutionRequestFieldScenarios() {
        return Stream.of(
                Arguments.of(
                        "missing top-level mandatory field: prosecutingAuthority absent",
                        base().remove("prosecutingAuthority").build(),
                        List.of("prosecutingAuthority")),
                Arguments.of(
                        "prosecutingAuthority too short: 'GAEAA0' has 6 characters (must be exactly 7)",
                        base().set("GAEAA0", "prosecutingAuthority").build(),
                        List.of("prosecutingAuthority", "minLength")),
                Arguments.of(
                        "prosecutingAuthority too long: 'GAEAA012' has 8 characters (must be exactly 7)",
                        base().set("GAEAA012", "prosecutingAuthority").build(),
                        List.of("prosecutingAuthority", "maxLength")),
                Arguments.of(
                        "prosecutingAuthority invalid characters: 'GAEAA!1' contains '!' — only [a-zA-Z0-9-] allowed",
                        base().set("GAEAA!1", "prosecutingAuthority").build(),
                        List.of("prosecutingAuthority", "does not match pattern"))
        );
    }

    static Stream<Arguments> prosecutionCaseLevelScenarios() {
        return Stream.of(
                Arguments.of(
                        "prosecutionCases is empty array — minItems is 1",
                        base().set(new JSONArray(), "prosecutionCases").build(),
                        List.of("prosecutionCases", "minimum")),
                Arguments.of(
                        "missing mandatory field: prosecution case urn absent",
                        base().remove(PROSECUTION_CASE + ".urn").build(),
                        List.of("urn")),
                Arguments.of(
                        "missing mandatory field: prosecution case defendants absent",
                        base().remove(PROSECUTION_CASE + ".defendants").build(),
                        List.of("defendants")),
                Arguments.of(
                        "defendants is empty array — minItems is 1",
                        base().set(new JSONArray(), PROSECUTION_CASE + ".defendants").build(),
                        List.of("defendants", "minimum")),
                Arguments.of(
                        "urn empty string — minLength is 1 and pattern requires at least one alphanumeric or hyphen character",
                        base().set("", PROSECUTION_CASE + ".urn").build(),
                        List.of("urn", "minLength")),
                Arguments.of(
                        "urn 'SCIV 12345' contains a space — pattern allows only [A-Za-z0-9-]",
                        base().set("SCIV 12345", PROSECUTION_CASE + ".urn").build(),
                        List.of("urn", "does not match pattern")),
                Arguments.of(
                        "urn 'SCIV!12345' contains '!' — pattern allows only [A-Za-z0-9-]",
                        base().set("SCIV!12345", PROSECUTION_CASE + ".urn").build(),
                        List.of("urn", "does not match pattern")),
                Arguments.of(
                        "urn too long: 37 characters exceeds maxLength of 36",
                        base().set("SCIV12345678901234567890123456789012X", PROSECUTION_CASE + ".urn").build(),
                        List.of("urn", "maxLength")),
                Arguments.of(
                        "informant too long: 95 characters exceeds maxLength of 92",
                        base().set("John Edward Alexander Thompson Robertson Fitzgerald MacAllister Williams Patterson Smith Junior", PROSECUTION_CASE + ".informant").build(),
                        List.of("informant", "maxLength")),
                Arguments.of(
                        "caseMarker too long: 'ABCDEFGHIJK' has 11 characters — maxLength is 10",
                        base().set("ABCDEFGHIJK", PROSECUTION_CASE + ".caseMarker").build(),
                        List.of("caseMarker", "maxLength")),
                Arguments.of(
                        "paymentReference too long: 38 characters exceeds maxLength of 37 (A37)",
                        base().set("PAY12345678901234567890123456789012XXX", PROSECUTION_CASE + ".paymentReference").build(),
                        List.of("paymentReference", "maxLength")),
                Arguments.of(
                        "paymentReference 'PAY-123' contains '-' — A37 allows only [A-Za-z0-9]",
                        base().set("PAY-123", PROSECUTION_CASE + ".paymentReference").build(),
                        List.of("paymentReference", "does not match pattern")),
                Arguments.of(
                        "paymentReference 'PAY 123' contains a space — A37 allows only [A-Za-z0-9]",
                        base().set("PAY 123", PROSECUTION_CASE + ".paymentReference").build(),
                        List.of("paymentReference", "does not match pattern")),
                Arguments.of(
                        "paymentReference 'PAY#123' contains '#' — A37 allows only [A-Za-z0-9]",
                        base().set("PAY#123", PROSECUTION_CASE + ".paymentReference").build(),
                        List.of("paymentReference", "does not match pattern")),
                Arguments.of(
                        "summonsCode too long: 'AB' has 2 characters — maxLength is 1",
                        base().set("AB", PROSECUTION_CASE + ".summonsCode").build(),
                        List.of("summonsCode", "maxLength")),

                // multi-prosecution-case: validation applies to all cases, not just the first
                Arguments.of(
                        "second prosecution case: urn absent — required field validated on every prosecution case",
                        baseMultiProsecutionCase().remove("prosecutionCases[1].urn").build(),
                        List.of("urn"))
        );
    }

    static Stream<Arguments> hearingDetailsScenarios() {
        return Stream.of(
                Arguments.of(
                        "missing mandatory field: hearingDetails.timeOfHearing absent",
                        base().remove("hearingDetails.timeOfHearing").build(),
                        List.of("timeOfHearing")),
                Arguments.of(
                        "timeOfHearing invalid format: '10-30-00' uses dashes — pattern requires colons (HH:MM:SS)",
                        base().set("10-30-00", "hearingDetails.timeOfHearing").build(),
                        List.of("timeOfHearing", "does not match pattern")),
                Arguments.of(
                        "missing mandatory field: hearingDetails.courtHearingLocation absent",
                        base().remove("hearingDetails.courtHearingLocation").build(),
                        List.of("courtHearingLocation")),
                Arguments.of(
                        "courtHearingLocation too short: '' is empty — minLength is 1",
                        base().set("", "hearingDetails.courtHearingLocation").build(),
                        List.of("courtHearingLocation", "minLength")),
                Arguments.of(
                        "courtHearingLocation too long: 'B01LY012' has 8 characters — maxLength is 7",
                        base().set("B01LY012", "hearingDetails.courtHearingLocation").build(),
                        List.of("courtHearingLocation", "maxLength")),
                Arguments.of(
                        "missing mandatory field: hearingDetails.dateOfHearing absent",
                        base().remove("hearingDetails.dateOfHearing").build(),
                        List.of("dateOfHearing")),
                Arguments.of(
                        "dateOfHearing wrong separator: '2011/11/17' uses slashes — ISO-8601 requires dashes (YYYY-MM-DD)",
                        base().set("2011/11/17", "hearingDetails.dateOfHearing").build(),
                        List.of("dateOfHearing", "does not match pattern")),
                Arguments.of(
                        "dateOfHearing invalid month: '2011-13-17' — month 13 does not exist",
                        base().set("2011-13-17", "hearingDetails.dateOfHearing").build(),
                        List.of("dateOfHearing", "does not match pattern")),
                Arguments.of(
                        "dateOfHearing invalid day: '2011-11-31' — November has 30 days",
                        base().set("2011-11-31", "hearingDetails.dateOfHearing").build(),
                        List.of("dateOfHearing", "does not match pattern"))
        );
    }

    static Stream<Arguments> defendantStructureScenarios() {
        return Stream.of(
                Arguments.of(
                        "defendant oneOf: neither individual nor organisation present — both options fail",
                        base().remove(DEFENDANT + ".individual").build(),
                        List.of("individual")),
                Arguments.of(
                        "defendant oneOf: both individual and organisation present — only one allowed",
                        base().set(new JSONObject("{\"organisationName\":\"Test Organisation Ltd\"}"), DEFENDANT + ".organisation").build(),
                        List.of("defendants")),
                Arguments.of(
                        "defendant oneOf: defendantDetails absent — required by both options",
                        base().remove(DEFENDANT + ".defendantDetails").build(),
                        List.of("defendantDetails")),
                Arguments.of(
                        "defendant offences: empty array — minItems is 1",
                        base().set(new JSONArray(), DEFENDANT + ".offences").build(),
                        List.of("offences", "minimum"))
        );
    }

    static Stream<Arguments> individualDefendantScenarios() {
        return Stream.of(
                Arguments.of(
                        "individual: nameDetails absent — required field",
                        base().remove(INDIVIDUAL + ".nameDetails").build(),
                        List.of("nameDetails")),
                Arguments.of(
                        "individual: gender absent — required field",
                        base().remove(INDIVIDUAL + ".gender").build(),
                        List.of("gender")),
                Arguments.of(
                        "individual: gender '5' is not a valid enum value — allowed: 0 (Not Known), 1 (Male), 2 (Female), 9 (Not Applicable)",
                        base().set(5, INDIVIDUAL + ".gender").build(),
                        List.of("gender", "is not a valid enum value")),
                Arguments.of(
                        "nameDetails: forename absent — required field",
                        base().remove(NAME_DETAILS + ".forename").build(),
                        List.of("forename")),
                Arguments.of(
                        "nameDetails: surname absent — required field",
                        base().remove(NAME_DETAILS + ".surname").build(),
                        List.of("surname")),
                Arguments.of(
                        "nameDetails: forename 'John  Lee' contains consecutive spaces — pattern prohibits adjacent spaces",
                        base().set("John  Lee", NAME_DETAILS + ".forename").build(),
                        List.of("forename", "does not match pattern")),
                Arguments.of(
                        "nameDetails: surname 'Van  Doe' contains consecutive spaces — pattern prohibits adjacent spaces",
                        base().set("Van  Doe", NAME_DETAILS + ".surname").build(),
                        List.of("surname", "does not match pattern")),
                Arguments.of(
                        "nameDetails: forename 37 characters exceeds maxLength of 35",
                        base().set("Alexandros Sebastian Montgomery-Jones", NAME_DETAILS + ".forename").build(),
                        List.of("forename", "maxLength")),
                Arguments.of(
                        "nameDetails: surname 37 characters exceeds maxLength of 35",
                        base().set("Alexandros Sebastian Montgomery-Jones", NAME_DETAILS + ".surname").build(),
                        List.of("surname", "maxLength")),
                Arguments.of(
                        "individual: dateOfBirth '2011/11/07' uses slashes — ISO-8601 requires dashes (YYYY-MM-DD)",
                        base().set("2011/11/07", INDIVIDUAL + ".dateOfBirth").build(),
                        List.of("dateOfBirth", "does not match pattern")),

                // multi-defendant: validation applies to all defendants, not just the first
                Arguments.of(
                        "second defendant: gender '5' is not valid — validation enforced on every defendant in the array",
                        baseMultiDefendant().set(5, "prosecutionCases[0].defendants[1].individual.gender").build(),
                        List.of("gender", "is not a valid enum value")),
                Arguments.of(
                        "second defendant: nameDetails absent — required field validated on every defendant",
                        baseMultiDefendant().remove("prosecutionCases[0].defendants[1].individual.nameDetails").build(),
                        List.of("nameDetails")),

                // optional individual fields — length / range constraints
                Arguments.of(
                        "individual: nationality 'ABCD' has 4 characters — maxLength is 3",
                        base().set("ABCD", INDIVIDUAL + ".nationality").build(),
                        List.of("nationality", "maxLength")),
                Arguments.of(
                        "individual: additionalNationality 'ABCD' has 4 characters — maxLength is 3",
                        base().set("ABCD", INDIVIDUAL + ".additionalNationality").build(),
                        List.of("additionalNationality", "maxLength")),
                Arguments.of(
                        "individual: occupation 55 characters exceeds maxLength of 54",
                        base().set("A".repeat(55), INDIVIDUAL + ".occupation").build(),
                        List.of("occupation", "maxLength")),
                Arguments.of(
                        "individual: driverNumber 17 characters exceeds maxLength of 16",
                        base().set("A".repeat(17), INDIVIDUAL + ".driverNumber").build(),
                        List.of("driverNumber", "maxLength")),
                Arguments.of(
                        "individual: languageRequirement 151 characters exceeds maxLength of 150",
                        base().set("A".repeat(151), INDIVIDUAL + ".languageRequirement").build(),
                        List.of("languageRequirement", "maxLength")),
                Arguments.of(
                        "individual: specificRequirements 151 characters exceeds maxLength of 150",
                        base().set("A".repeat(151), INDIVIDUAL + ".specificRequirements").build(),
                        List.of("specificRequirements", "maxLength")),
                Arguments.of(
                        "individual: nationalInsuranceNumber 10 characters exceeds maxLength of 9",
                        base().set("AB123456CC", INDIVIDUAL + ".nationalInsuranceNumber").build(),
                        List.of("nationalInsuranceNumber", "maxLength")),
                Arguments.of(
                        "individual: nationalInsuranceNumber 6 characters is below minLength of 9",
                        base().set("AB1234", INDIVIDUAL + ".nationalInsuranceNumber").build(),
                        List.of("nationalInsuranceNumber", "minLength")),
                Arguments.of(
                        "individual: observedEthnicity 7 is above the maximum of 6",
                        base().set(7, INDIVIDUAL + ".observedEthnicity").build(),
                        List.of("observedEthnicity", "is not less or equal to 6")),
                Arguments.of(
                        "individual: observedEthnicity -1 is below the minimum of 0",
                        base().set(-1, INDIVIDUAL + ".observedEthnicity").build(),
                        List.of("observedEthnicity", "is not greater or equal to 0")),
                Arguments.of(
                        "individual: ethnicity 'W12' has 3 characters — maxLength is 2",
                        base().set("W12", INDIVIDUAL + ".ethnicity").build(),
                        List.of("ethnicity", "maxLength")),
                Arguments.of(
                        "individual: ethnicity 'White British' (description instead of code) exceeds maxLength of 2",
                        base().set("White British", INDIVIDUAL + ".ethnicity").build(),
                        List.of("ethnicity", "maxLength")),

                // optional name-details fields — length constraints
                Arguments.of(
                        "nameDetails: title 36 characters exceeds maxLength of 35",
                        base().set("A".repeat(36), NAME_DETAILS + ".title").build(),
                        List.of("title", "maxLength")),
                Arguments.of(
                        "nameDetails: forename2 36 characters exceeds maxLength of 35",
                        base().set("A".repeat(36), NAME_DETAILS + ".forename2").build(),
                        List.of("forename2", "maxLength")),
                Arguments.of(
                        "nameDetails: forename3 36 characters exceeds maxLength of 35",
                        base().set("A".repeat(36), NAME_DETAILS + ".forename3").build(),
                        List.of("forename3", "maxLength"))
        );
    }

    static Stream<Arguments> organisationDefendantScenarios() {
        return Stream.of(
                Arguments.of(
                        "organisation: organisationName absent — required field",
                        baseOrg().remove(DEFENDANT + ".organisation.organisationName").build(),
                        List.of("organisationName")),
                Arguments.of(
                        "organisation: organisationName 259 characters exceeds maxLength of 255",
                        baseOrg().set("International Law Enforcement Agency for Civil Prosecution Services United Kingdom Division Regional Office for South East England Metropolitan Area Compliance and Legal Services Department Regulatory Affairs Unit Alpha Beta Gamma Delta Epsilon Zeta Eta Theta",
                                DEFENDANT + ".organisation.organisationName").build(),
                        List.of("organisationName", "maxLength"))
        );
    }

    static Stream<Arguments> parentGuardianScenarios() {
        return Stream.of(

                Arguments.of(
                        "parentGuardian oneOf: neither individual nor organisation present — both oneOf options fail",
                        baseYouthIndividualParentGuardian().remove(PG_INDIVIDUAL).build(),
                        List.of("individual")),
                Arguments.of(
                        "parentGuardian oneOf: both individual and organisation present — only one allowed",
                        baseYouthIndividualParentGuardian().set(new JSONObject("{\"organisationName\":\"Care UK Ltd\"}"), PARENT_GUARDIAN + ".organisation").build(),
                        List.of("parentGuardian")),
                Arguments.of(
                        "parentGuardian: address absent — required by both oneOf options",
                        baseYouthIndividualParentGuardian().remove(PARENT_GUARDIAN + ".address").build(),
                        List.of("address")),

                Arguments.of(
                        "parentGuardian individual: nameDetails absent — required field",
                        baseYouthIndividualParentGuardian().remove(PG_NAME_DETAILS).build(),
                        List.of("nameDetails")),
                Arguments.of(
                        "parentGuardian individual: gender absent — required field",
                        baseYouthIndividualParentGuardian().remove(PG_INDIVIDUAL + ".gender").build(),
                        List.of("gender")),

                Arguments.of(
                        "parentGuardian nameDetails: surname absent — only required field in parent-guardian-name-details",
                        baseYouthIndividualParentGuardian().remove(PG_NAME_DETAILS + ".surname").build(),
                        List.of("surname")),

                Arguments.of(
                        "parentGuardian nameDetails: title 'Dr' does not match pattern — only Mr, Mrs, Ms, Miss allowed",
                        baseYouthIndividualParentGuardian().set("Dr", PG_NAME_DETAILS + ".title").build(),
                        List.of("title", "does not match pattern")),

                Arguments.of(
                        "parentGuardian individual: observedEthnicity 7 is above the maximum of 6",
                        baseYouthIndividualParentGuardian().set(7, PG_INDIVIDUAL + ".observedEthnicity").build(),
                        List.of("observedEthnicity", "is not less or equal to 6")),
                Arguments.of(
                        "parentGuardian individual: observedEthnicity -1 is below the minimum of 0",
                        baseYouthIndividualParentGuardian().set(-1, PG_INDIVIDUAL + ".observedEthnicity").build(),
                        List.of("observedEthnicity", "is not greater or equal to 0")),
                Arguments.of(
                        "parentGuardian individual: selfDefinedEthnicity 'ABC' has 3 characters — maxLength is 2",
                        baseYouthIndividualParentGuardian().set("ABC", PG_INDIVIDUAL + ".selfDefinedEthnicity").build(),
                        List.of("selfDefinedEthnicity", "maxLength"))
        );
    }

    static Stream<Arguments> defendantDetailsScenarios() {
        return Stream.of(
                Arguments.of(
                        "defendantDetails: prosecutorDefendantId absent — required field",
                        base().remove(DEFENDANT_DETAILS + ".prosecutorDefendantId").build(),
                        List.of("prosecutorDefendantId")),
                Arguments.of(
                        "defendantDetails: documentationLanguage absent — required field",
                        base().remove(DEFENDANT_DETAILS + ".documentationLanguage").build(),
                        List.of("documentationLanguage")),
                Arguments.of(
                        "defendantDetails: hearingLanguage absent — required field",
                        base().remove(DEFENDANT_DETAILS + ".hearingLanguage").build(),
                        List.of("hearingLanguage")),
                Arguments.of(
                        "defendantDetails: address absent — required field",
                        base().remove(DEFENDANT_DETAILS + ".address").build(),
                        List.of("address")),
                Arguments.of(
                        "defendantDetails: prosecutorCosts '1000' missing decimal places — money pattern requires '1000.00'",
                        base().set("1000", DEFENDANT_DETAILS + ".prosecutorCosts").build(),
                        List.of("prosecutorCosts", "does not match pattern")),
                Arguments.of(
                        "defendantDetails: prosecutorDefendantId 37 characters exceeds maxLength of 36",
                        base().set("A".repeat(37), DEFENDANT_DETAILS + ".prosecutorDefendantId").build(),
                        List.of("prosecutorDefendantId", "maxLength")),
                Arguments.of(
                        "defendantDetails: prosecutorDefendantId empty string — pattern requires at least one alphanumeric or hyphen character",
                        base().set("", DEFENDANT_DETAILS + ".prosecutorDefendantId").build(),
                        List.of("prosecutorDefendantId", "does not match pattern"))
        );
    }

    static Stream<Arguments> offenceLevelScenarios() {
        return Stream.of(
                Arguments.of(
                        "offence: offenceDetails absent — required field",
                        base().remove(OFFENCE + ".offenceDetails").build(),
                        List.of("offenceDetails")),
                Arguments.of(
                        "offence: arrestDate '2011/11/02' uses slashes — ISO-8601 requires dashes (YYYY-MM-DD)",
                        base().set("2011/11/02", OFFENCE + ".arrestDate").build(),
                        List.of("arrestDate", "does not match pattern")),
                Arguments.of(
                        "offence: statementOfFacts 4001 characters exceeds maxLength of 4000",
                        base().set("A".repeat(4001), OFFENCE + ".statementOfFacts").build(),
                        List.of("statementOfFacts", "maxLength")),
                Arguments.of(
                        "offence: statementOfFactsWelsh 4001 characters exceeds maxLength of 4000",
                        base().set("A".repeat(4001), OFFENCE + ".statementOfFactsWelsh").build(),
                        List.of("statementOfFactsWelsh", "maxLength"))
        );
    }

    static Stream<Arguments> offenceDetailsScenarios() {
        return Stream.of(
                Arguments.of(
                        "offenceDetails: cjsOffenceCode absent — required field",
                        base().remove(OFFENCE_DETAILS + ".cjsOffenceCode").build(),
                        List.of("cjsOffenceCode")),
                Arguments.of(
                        "offenceDetails: offenceSequenceNo absent — required field",
                        base().remove(OFFENCE_DETAILS + ".offenceSequenceNo").build(),
                        List.of("offenceSequenceNo")),
                Arguments.of(
                        "offenceDetails: offenceWording absent — required field",
                        base().remove(OFFENCE_DETAILS + ".offenceWording").build(),
                        List.of("offenceWording")),
                Arguments.of(
                        "offenceDetails: cjsOffenceCode empty string — minLength is 1",
                        base().set("", OFFENCE_DETAILS + ".cjsOffenceCode").build(),
                        List.of("cjsOffenceCode", "minLength")),
                Arguments.of(
                        "offenceDetails: cjsOffenceCode 'MS155030X' has 9 characters — maxLength is 8",
                        base().set("MS155030X", OFFENCE_DETAILS + ".cjsOffenceCode").build(),
                        List.of("cjsOffenceCode", "maxLength")),
                Arguments.of(
                        "offenceDetails: offenceSequenceNo 0 is below minimum of 1",
                        base().set(0, OFFENCE_DETAILS + ".offenceSequenceNo").build(),
                        List.of("offenceSequenceNo", "is not greater or equal to")),
                Arguments.of(
                        "offenceDetails: offenceWording empty string — minLength is 1",
                        base().set("", OFFENCE_DETAILS + ".offenceWording").build(),
                        List.of("offenceWording", "minLength")),
                Arguments.of(
                        "offenceDetails: offenceWording 2501 characters exceeds maxLength of 2500",
                        base().set("A".repeat(2501), OFFENCE_DETAILS + ".offenceWording").build(),
                        List.of("offenceWording", "maxLength")),
                Arguments.of(
                        "offenceDetails: offenceLocation 81 characters exceeds maxLength of 80",
                        base().set("A".repeat(81), OFFENCE_DETAILS + ".offenceLocation").build(),
                        List.of("offenceLocation", "maxLength")),
                Arguments.of(
                        "offenceDetails: laidDate absent — required field",
                        base().remove(OFFENCE_DETAILS + ".laidDate").build(),
                        List.of("laidDate")),
                Arguments.of(
                        "offenceDetails: laidDate '2011/11/02' uses slashes — ISO-8601 requires dashes (YYYY-MM-DD)",
                        base().set("2011/11/02", OFFENCE_DETAILS + ".laidDate").build(),
                        List.of("laidDate", "does not match pattern")),
                Arguments.of(
                        "offenceDetails: laidDate '2011-13-02' — month 13 does not exist",
                        base().set("2011-13-02", OFFENCE_DETAILS + ".laidDate").build(),
                        List.of("laidDate", "does not match pattern")),
                Arguments.of(
                        "offenceDetails: laidDate '2011-11-31' — November has 30 days",
                        base().set("2011-11-31", OFFENCE_DETAILS + ".laidDate").build(),
                        List.of("laidDate", "does not match pattern")),
                Arguments.of(
                        "offenceDetails: prosecutorCompensation '1500' missing decimal places (expected '1500.00')",
                        base().set("1500", OFFENCE_DETAILS + ".prosecutorCompensation").build(),
                        List.of("prosecutorCompensation", "does not match pattern")),
                Arguments.of(
                        "offenceDetails: offenceCommittedDate '2011/11/02' uses slashes — ISO-8601 requires dashes",
                        base().set("2011/11/02", OFFENCE_DETAILS + ".offenceCommittedDate").build(),
                        List.of("offenceCommittedDate", "does not match pattern")),
                Arguments.of(
                        "offenceDetails: offenceCommittedEndDate '2011/11/02' uses slashes — ISO-8601 requires dashes",
                        base().set("2011/11/02", OFFENCE_DETAILS + ".offenceCommittedEndDate").build(),
                        List.of("offenceCommittedEndDate", "does not match pattern")),
                Arguments.of(
                        "offenceDetails: offenceWordingWelsh 2501 characters exceeds maxLength of 2500",
                        base().set("A".repeat(2501), OFFENCE_DETAILS + ".offenceWordingWelsh").build(),
                        List.of("offenceWordingWelsh", "maxLength")),

                // multi-offence: validation applies to all offences, not just the first
                Arguments.of(
                        "second offence: laidDate absent — required field validated on every offence in the array",
                        baseMultiOffence().remove("prosecutionCases[0].defendants[0].offences[1].offenceDetails.laidDate").build(),
                        List.of("laidDate")),
                Arguments.of(
                        "second offence: laidDate '2011/11/03' uses slashes — format validated on every offence",
                        baseMultiOffence().set("2011/11/03", "prosecutionCases[0].defendants[0].offences[1].offenceDetails.laidDate").build(),
                        List.of("laidDate", "does not match pattern"))
        );
    }
}
