-- Never edit this file after it was used. For a change, add V2__....sql.
create table app_user (
    id            uuid        primary key,
    -- Always in lower case. The request checks the length.
    email         text        not null,
    password_hash text        not null,
    created_at    timestamptz not null,
    -- Two requests at the same moment cannot create the same account twice.
    constraint app_user_email_unique unique (email)
);
