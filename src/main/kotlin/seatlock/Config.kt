package seatlock

data class Config(
    val dbUrl: String,
    val dbUser: String,
    val dbPassword: String,
) {
    companion object {
        /** Defaults match the database in compose.yaml. */
        fun fromEnv() = Config(
            dbUrl = System.getenv("DB_URL") ?: "jdbc:postgresql://localhost:5433/seatlock",
            dbUser = System.getenv("DB_USER") ?: "seatlock",
            dbPassword = System.getenv("DB_PASSWORD") ?: "seatlock",
        )
    }
}
