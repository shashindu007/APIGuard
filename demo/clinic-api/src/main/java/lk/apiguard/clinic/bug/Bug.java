package lk.apiguard.clinic.bug;

/** The bugs that we put in on purpose. Each one is used only in the code of its own endpoint. */
public enum Bug {

    /** GET /appointments/{id} has no owner check. */
    B01,
    /** PUT /appointments/{id} has no owner check. */
    B02,
    /** DELETE /appointments/{id} has no owner check. */
    B03,
    /** GET /reports/{id} has no owner check. */
    B04,
    /** DELETE /reports/{id} has no owner check. */
    B05,
    /** GET /reports returns the reports of all patients. */
    B06,
    /** GET /family-members/{id} works without login. */
    B07,
    /** PUT /family-members/{id} answers 403 to another patient, but saves the change. */
    B08,
    /** GET /appointments/search accepts the ID of another patient. */
    B09,
    /** GET /admin/users opens for every logged-in user. */
    B10
}
