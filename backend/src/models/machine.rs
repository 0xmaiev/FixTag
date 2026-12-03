use {
    chrono::{DateTime, Utc},
    serde::{Deserialize, Serialize},
    uuid::Uuid,
};

#[derive(Debug, Serialize, Deserialize, sqlx::FromRow, utoipa::ToSchema)]
pub struct Machine {
    pub id: Uuid,
    /// The client or public entity that owns it
    pub organization_id: Uuid,
    /// Who made it and services it, their staff see it and its incidents
    pub manufacturer_id: Uuid,
    /// Also what the QR code on the machine encodes
    pub serial_number: String,
    pub model: String,
    /// Where it is, if known. Puts the incidents reported without GPS on the map
    pub latitude: Option<f64>,
    pub longitude: Option<f64>,
    pub created_at: DateTime<Utc>,
}

/// Columns to select for a [`Machine`] from `machines m`, as a literal for `concat!`.
#[macro_export]
macro_rules! machine_columns {
    () => {
        "m.id, m.organization_id, m.manufacturer_id, m.serial_number, m.model, m.latitude, \
         m.longitude, m.created_at"
    };
}
