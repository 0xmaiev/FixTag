use {
    crate::{
        Result,
        auth::MIN_PASSWORD_LEN,
        error::{Error, ErrorBody},
        models::User,
        routes::{
            login::{TokenResponse, issue_tokens},
            users::{hash_in_background, valid_email},
        },
        state::State as AppState,
        user_columns,
    },
    axum::{Json, extract::State, http::StatusCode},
    serde::Deserialize,
    std::sync::Arc,
};

#[derive(Deserialize, utoipa::ToSchema)]
pub struct CitizenSignUp {
    pub name: String,
    pub email: String,
    /// At least 8 characters
    pub password: String,
}

/// POST, creates a citizen's account and logs them in. The only open sign-up: the accounts of
/// organizations are created by their gestor, with a temporary password. There's no email
/// verification, like for the rest of the accounts.
#[utoipa::path(
    post,
    path = "/citizens",
    tag = "auth",
    request_body = CitizenSignUp,
    responses(
        (status = 201, description = "Signed up and logged in", body = TokenResponse),
        (status = 400, description = "Empty name, invalid email, or a password shorter than 8 characters", body = ErrorBody),
        (status = 409, description = "Email already in use", body = ErrorBody),
    ),
)]
pub async fn register_citizen(
    State(state): State<Arc<AppState>>,
    Json(input): Json<CitizenSignUp>,
) -> Result<(StatusCode, Json<TokenResponse>)> {
    let name = input.name.trim();
    let email = input.email.trim();
    if name.is_empty() {
        return Err(Error::BadRequest("name can't be empty".into()));
    }
    if !valid_email(email) {
        return Err(Error::BadRequest("invalid email".into()));
    }
    if input.password.chars().count() < MIN_PASSWORD_LEN {
        return Err(Error::BadRequest(format!(
            "the password needs at least {MIN_PASSWORD_LEN} characters"
        )));
    }

    let password_hash = hash_in_background(input.password).await?;
    let mut tx = state.db.begin().await?;
    let user = sqlx::query_as::<_, User>(concat!(
        "INSERT INTO users AS u (name, email, password_hash, role)
         VALUES ($1, $2, $3, 'cidadao')
         RETURNING ",
        user_columns!()
    ))
    .bind(name)
    .bind(email)
    .bind(password_hash)
    .fetch_one(&mut *tx)
    .await
    .map_err(|e| match &e {
        sqlx::Error::Database(db) if db.constraint() == Some("users_email_key") => {
            Error::Conflict("that email is already in use".into())
        }
        _ => e.into(),
    })?;

    let tokens = issue_tokens(&state, &mut *tx, user).await?;
    tx.commit().await?;
    Ok((StatusCode::CREATED, Json(tokens)))
}
