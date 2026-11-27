package ar.edu.anden

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class Robot(val id: String, val sector: String, val battery: Int)

interface FleetApi {
    @GET("fleet") suspend fun read(): List<Robot>
}

/** La ronda recibida no cumple las reglas: se rechaza completa y no se toca la copia local. */
class InvalidRoundException(message: String) : Exception(message)

/** Valida la respuesta de la API como entrada externa, antes de guardarla. */
object RoundValidator {
    @Suppress("SENSELESS_COMPARISON")
    fun check(rows: List<Robot>?): List<Robot> {
        if (rows == null) throw InvalidRoundException("Ronda rechazada: la respuesta no trae unidades. Se conserva la última copia válida.")
        rows.forEach { robot ->
            // Gson puede dejar null en campos no anulables si faltan en el JSON
            if (robot == null || robot.id == null || robot.id.isBlank() || robot.sector == null)
                throw InvalidRoundException("Ronda rechazada: hay una unidad sin id o sector. Se conserva la última copia válida.")
            if (robot.battery !in 0..100)
                throw InvalidRoundException("Ronda rechazada: ${robot.id} informa batería ${robot.battery} % (fuera de 0..100). Se conserva la última copia válida.")
        }
        val repeated = rows.groupBy { it.id }.filterValues { it.size > 1 }.keys
        if (repeated.isNotEmpty())
            throw InvalidRoundException("Ronda rechazada: id repetido (${repeated.joinToString()}). Se conserva la última copia válida.")
        return rows // una ronda vacía es válida
    }
}

class FleetStore(context: Context) : SQLiteOpenHelper(context, "anden.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE fleet(id TEXT PRIMARY KEY, sector TEXT NOT NULL, battery INTEGER NOT NULL)")
        db.execSQL("INSERT INTO fleet VALUES ('DEMO-01','Taller (muestra)',68)")
        createReviewed(db)
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createReviewed(db)
    }
    // Tabla aparte: replace() borra fleet en cada ronda, pero las revisiones se conservan
    private fun createReviewed(db: SQLiteDatabase) =
        db.execSQL("CREATE TABLE IF NOT EXISTS reviewed(id TEXT PRIMARY KEY)")

    fun read(): List<Robot> = readableDatabase.rawQuery(
        "SELECT id,sector,battery FROM fleet ORDER BY id", null
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) add(Robot(cursor.getString(0), cursor.getString(1), cursor.getInt(2)))
        }
    }

    fun replace(rows: List<Robot>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("fleet", null, null)
            rows.forEach { robot ->
                val values = ContentValues().apply {
                    put("id", robot.id)
                    put("sector", robot.sector)
                    put("battery", robot.battery)
                }
                db.insertOrThrow("fleet", null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Idempotente: la clave primaria + IGNORE hace que marcar dos veces deje una sola fila. */
    fun markReviewed(id: String) {
        val values = ContentValues().apply { put("id", id) }
        writableDatabase.insertWithOnConflict("reviewed", null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun reviewed(): Set<String> = readableDatabase.rawQuery("SELECT id FROM reviewed", null).use { cursor ->
        buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) }
    }
}

class FleetRepository(context: Context) {
    private val store = FleetStore(context)
    private val api = Retrofit.Builder().baseUrl("http://localhost:8765/")
        .addConverterFactory(GsonConverterFactory.create()).build().create(FleetApi::class.java)

    fun local() = store.read()

    /** Primero valida; si la ronda es inválida lanza la excepción y la base queda como estaba. */
    suspend fun refresh(): List<Robot> {
        val rows = RoundValidator.check(api.read())
        store.replace(rows)
        return local()
    }

    fun reviewed() = store.reviewed()
    fun markReviewed(id: String) = store.markReviewed(id)
    fun close() = store.close()
}
