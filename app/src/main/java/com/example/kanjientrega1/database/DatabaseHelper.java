package com.example.kanjientrega1.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "kanji.db";
    private static final int DATABASE_VERSION = 2; // Incrementa a 2


    public static final String TABLE_CARACTERES = "caracteres";
    public static final String COLUMN_ID = "caracter_id";
    public static final String COLUMN_UTF = "caracter_utf";
    public static final String COLUMN_SIGNIFICADO = "caracter_significado";
    public static final String COLUMN_KUNYOMI = "caracter_kunyomi";
    public static final String COLUMN_ONYOMI = "caracter_onyomi";
    public static final String COLUMN_API_SVG = "caracter_path_api_svg";
    public static final String COLUMN_LOCAL_SVG = "caracter_path_local_svg";

    public static final String COLUMN_STROKE_IMAGES = "caracter_stroke_images";
    public static final String COLUMN_ESTADO = "caracter_estado";
    public static final String COLUMN_SIGUIENTE_REVISION = "caracter_siguiente_revision";
    public static final String COLUMN_RACHA_ACIERTOS = "caracter_racha_aciertos";
    public static final String COLUMN_FECHA_CREACION = "caracter_fecha_creacion";
    public static final String COLUMN_ULTIMA_REVISION = "caracter_ultima_revision";

    private static final String CREATE_TABLE_CARACTERES =
            "CREATE TABLE " + TABLE_CARACTERES + "(" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
                    COLUMN_UTF + " TEXT NOT NULL UNIQUE," +
                    COLUMN_SIGNIFICADO + " TEXT," +
                    COLUMN_KUNYOMI + " TEXT," +
                    COLUMN_ONYOMI + " TEXT," +
                    COLUMN_API_SVG + " TEXT," +
                    COLUMN_LOCAL_SVG + " TEXT," +
                    COLUMN_STROKE_IMAGES + " TEXT," + // NUEVO: Todas las imágenes como JSON
                    COLUMN_ESTADO + " INTEGER DEFAULT 0," +
                    COLUMN_SIGUIENTE_REVISION + " INTEGER," +
                    COLUMN_RACHA_ACIERTOS + " INTEGER DEFAULT 0," +
                    COLUMN_FECHA_CREACION + " INTEGER," +
                    COLUMN_ULTIMA_REVISION + " INTEGER" +
                    ");";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_CARACTERES);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Versión 2: agregar columna stroke_images
            db.execSQL("ALTER TABLE " + TABLE_CARACTERES +
                    " ADD COLUMN " + COLUMN_STROKE_IMAGES + " TEXT");
        }
        // Agrega más condiciones si necesitas más migraciones
    }


    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setLocale(Locale.getDefault());
    }
}