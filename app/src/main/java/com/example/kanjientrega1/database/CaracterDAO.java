package com.example.kanjientrega1.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.example.kanjientrega1.models.Caracter;
import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONException;
import java.util.ArrayList;

public class CaracterDAO {
    private DatabaseHelper dbHelper;
    private SQLiteDatabase database;

    public CaracterDAO(Context context) {
        dbHelper = new DatabaseHelper(context);
    }

    public void open() {
        database = dbHelper.getWritableDatabase();
    }

    public void close() {
        dbHelper.close();
    }

    public long insertarCaracter(Caracter caracter) {
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_UTF, caracter.getUtf());
        values.put(DatabaseHelper.COLUMN_SIGNIFICADO, caracter.getSignificado());
        values.put(DatabaseHelper.COLUMN_KUNYOMI, caracter.getKunyomi());
        values.put(DatabaseHelper.COLUMN_ONYOMI, caracter.getOnyomi());
        values.put(DatabaseHelper.COLUMN_API_SVG, caracter.getApiSvg());
        values.put(DatabaseHelper.COLUMN_LOCAL_SVG, caracter.getLocalSvg());
        if (caracter.getStrokeImages() != null && !caracter.getStrokeImages().isEmpty()) {
            values.put(DatabaseHelper.COLUMN_STROKE_IMAGES,
                    convertirListaAJson(caracter.getStrokeImages()));
        }
        values.put(DatabaseHelper.COLUMN_ESTADO, caracter.getEstado());
        values.put(DatabaseHelper.COLUMN_SIGUIENTE_REVISION, caracter.getSiguienteRevision());
        values.put(DatabaseHelper.COLUMN_RACHA_ACIERTOS, caracter.getRachaAciertos());
        values.put(DatabaseHelper.COLUMN_FECHA_CREACION, System.currentTimeMillis());

        return database.insert(DatabaseHelper.TABLE_CARACTERES, null, values);
    }




    public Caracter obtenerSiguienteRevision() {
        long ahora = System.currentTimeMillis();

        String query = "SELECT * FROM " + DatabaseHelper.TABLE_CARACTERES + " WHERE " +
                "(" + DatabaseHelper.COLUMN_ESTADO + " = " + Caracter.ESTADO_FALLO +
                " AND " + DatabaseHelper.COLUMN_SIGUIENTE_REVISION + " <= ?) OR " +
                "(" + DatabaseHelper.COLUMN_ESTADO + " = " + Caracter.ESTADO_ACIERTO +
                " AND " + DatabaseHelper.COLUMN_SIGUIENTE_REVISION + " <= ?) OR " +
                "(" + DatabaseHelper.COLUMN_ESTADO + " = " + Caracter.ESTADO_POR_APRENDER + ") " +
                "ORDER BY " + DatabaseHelper.COLUMN_ESTADO + " DESC, " +
                DatabaseHelper.COLUMN_SIGUIENTE_REVISION + " ASC LIMIT 1";

        Cursor cursor = database.rawQuery(query, new String[]{String.valueOf(ahora), String.valueOf(ahora)});

        Caracter caracter = null;
        if (cursor != null && cursor.moveToFirst()) {
            caracter = cursorToCaracter(cursor);
            cursor.close();
        }

        return caracter;
    }

    public void actualizarDespuesRevision(int caracterId, boolean acierto) {
        Caracter caracter = obtenerCaracterPorId(caracterId);
        if (caracter == null) return;

        int nuevaRacha = acierto ? caracter.getRachaAciertos() + 1 : 0;
        int nuevoEstado = acierto ? Caracter.ESTADO_ACIERTO : Caracter.ESTADO_FALLO;

        long intervalo = (long) (Math.pow(5, nuevaRacha) * 60 * 1000);
        long siguienteRevision = System.currentTimeMillis() + intervalo;

        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_ESTADO, nuevoEstado);
        values.put(DatabaseHelper.COLUMN_RACHA_ACIERTOS, nuevaRacha);
        values.put(DatabaseHelper.COLUMN_SIGUIENTE_REVISION, siguienteRevision);
        values.put(DatabaseHelper.COLUMN_ULTIMA_REVISION, System.currentTimeMillis());

        database.update(DatabaseHelper.TABLE_CARACTERES, values,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(caracterId)});
    }

    public List<Caracter> obtenerTodosCaracteres() {
        List<Caracter> caracteres = new ArrayList<>();
        Cursor cursor = database.query(DatabaseHelper.TABLE_CARACTERES,
                null, null, null, null, null,
                DatabaseHelper.COLUMN_ESTADO + " DESC, " +
                        DatabaseHelper.COLUMN_UTF + " ASC");

        if (cursor != null) {
            while (cursor.moveToNext()) {
                caracteres.add(cursorToCaracter(cursor));
            }
            cursor.close();
        }

        return caracteres;
    }

    public boolean existeCaracter(String utf) {
        if (utf == null || utf.trim().isEmpty()) {
            return false;
        }

        try {
            Cursor cursor = database.rawQuery(
                    "SELECT " + DatabaseHelper.COLUMN_ID + " FROM " + DatabaseHelper.TABLE_CARACTERES +
                            " WHERE " + DatabaseHelper.COLUMN_UTF + " = ? COLLATE UNICODE",
                    new String[]{utf.trim()}
            );

            boolean existe = (cursor != null && cursor.getCount() > 0);
            if (cursor != null) cursor.close();

            return existe;
        } catch (Exception e) {
            Log.e("error viendo si ya hay caracter local en el dao", "Error verificando: " + utf, e);
            return false;
        }
    }



    private Caracter cursorToCaracter(Cursor cursor) {
        Caracter caracter = new Caracter();
        caracter.setId(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ID)));
        caracter.setUtf(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_UTF)));
        caracter.setSignificado(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_SIGNIFICADO)));
        caracter.setKunyomi(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_KUNYOMI)));
        caracter.setOnyomi(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ONYOMI)));
        caracter.setApiSvg(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_API_SVG)));
        caracter.setLocalSvg(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_LOCAL_SVG)));
        String strokeImagesJson = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_STROKE_IMAGES));
        if (strokeImagesJson != null && !strokeImagesJson.isEmpty()) {
            List<String> images = convertirJsonALista(strokeImagesJson);
            caracter.setStrokeImages(images);
        }
        caracter.setEstado(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ESTADO)));
        caracter.setSiguienteRevision(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_SIGUIENTE_REVISION)));
        caracter.setRachaAciertos(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_RACHA_ACIERTOS)));
        caracter.setFechaCreacion(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_FECHA_CREACION)));
        caracter.setUltimaRevision(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ULTIMA_REVISION)));

        return caracter;
    }

    public Caracter obtenerCaracterPorId(int id) {
        Cursor cursor = database.query(DatabaseHelper.TABLE_CARACTERES,
                null, DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null);

        Caracter caracter = null;
        if (cursor != null && cursor.moveToFirst()) {
            caracter = cursorToCaracter(cursor);
            cursor.close();
        }

        return caracter;
    }

    public Caracter obtenerCaracterPorUtf(String caracterUtf) {
        if (caracterUtf == null || caracterUtf.trim().isEmpty()) {
            return null;
        }

        try {
            String query = "SELECT * FROM " + DatabaseHelper.TABLE_CARACTERES +
                    " WHERE " + DatabaseHelper.COLUMN_UTF + " = ? COLLATE UNICODE";

            Cursor cursor = database.rawQuery(query, new String[]{caracterUtf.trim()});

            Caracter caracter = null;
            if (cursor != null && cursor.moveToFirst()) {
                caracter = cursorToCaracter(cursor);
                cursor.close();
            }

            return caracter;
        } catch (Exception e) {
            Log.e("error buscando caracter por UTF en el dao", "Error buscando carácter: " + caracterUtf, e);
            return null;
        }
    }

    public int obtenerCantidadDeCaracteresPendientesDeRevision() {
        long ahora = System.currentTimeMillis();

        String query = "SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_CARACTERES +
                " WHERE (" + DatabaseHelper.COLUMN_ESTADO + " = " + Caracter.ESTADO_FALLO +
                " AND " + DatabaseHelper.COLUMN_SIGUIENTE_REVISION + " <= ?) OR " +
                "(" + DatabaseHelper.COLUMN_ESTADO + " = " + Caracter.ESTADO_ACIERTO +
                " AND " + DatabaseHelper.COLUMN_SIGUIENTE_REVISION + " <= ?) OR " +
                "(" + DatabaseHelper.COLUMN_ESTADO + " = " + Caracter.ESTADO_POR_APRENDER + ")";

        Cursor cursor = database.rawQuery(query, new String[]{String.valueOf(ahora), String.valueOf(ahora)});

        int cantidad = 0;
        if (cursor != null && cursor.moveToFirst()) {
            cantidad = cursor.getInt(0);
            cursor.close();
        }

        return cantidad;
    }

    public List<Caracter> obtenerCaracteresPorEstado(int estado) {
        List<Caracter> caracteres = new ArrayList<>();

        Cursor cursor = database.query(DatabaseHelper.TABLE_CARACTERES,
                null,
                DatabaseHelper.COLUMN_ESTADO + " = ?",
                new String[]{String.valueOf(estado)},
                null, null,
                DatabaseHelper.COLUMN_UTF + " ASC");

        if (cursor != null) {
            while (cursor.moveToNext()) {
                caracteres.add(cursorToCaracter(cursor));
            }
            cursor.close();
        }

        return caracteres;
    }

    public boolean eliminarCaracter(int caracterId, Context context) {
        try {
            Caracter caracter = obtenerCaracterPorId(caracterId);
            if (caracter != null && caracter.getLocalSvg() != null) {
                eliminarArchivoSvg(context, caracter.getLocalSvg());
            }

            int resultado = database.delete(DatabaseHelper.TABLE_CARACTERES,
                    DatabaseHelper.COLUMN_ID + " = ?",
                    new String[]{String.valueOf(caracterId)});
            return resultado > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private void eliminarArchivoSvg(Context context, String fileName) {
        try {
            java.io.File file = new java.io.File(context.getFilesDir(), fileName);
            if (file.exists()) {
                boolean deleted = file.delete();
                if (!deleted) {
                    Log.e("eliminando en el DAO", "No se pudo eliminar -> " + fileName);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String convertirListaAJson(List<String> lista) {
        try {
            JSONArray jsonArray = new JSONArray();
            for (String item : lista) {
                jsonArray.put(item);
            }
            return jsonArray.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return "[]";
        }
    }

    private List<String> convertirJsonALista(String jsonString) {
        List<String> lista = new ArrayList<>();
        try {
            JSONArray jsonArray = new JSONArray(jsonString);
            for (int i = 0; i < jsonArray.length(); i++) {
                lista.add(jsonArray.getString(i));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return lista;
    }

    // En CaracterDAO.java, agregar método:
    public void actualizarCaracterCompleto(int caracterId, boolean acierto, int nuevaRacha, long siguienteRevision) {
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_ESTADO, acierto ? Caracter.ESTADO_ACIERTO : Caracter.ESTADO_FALLO);
        values.put(DatabaseHelper.COLUMN_RACHA_ACIERTOS, nuevaRacha);
        values.put(DatabaseHelper.COLUMN_SIGUIENTE_REVISION, siguienteRevision);
        values.put(DatabaseHelper.COLUMN_ULTIMA_REVISION, System.currentTimeMillis());

        database.update(DatabaseHelper.TABLE_CARACTERES, values,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(caracterId)});
    }

    public void limpiarTodosCaracteres() {
        try {
            database.delete(DatabaseHelper.TABLE_CARACTERES, null, null);
            Log.d("CaracterDAO", "Todos los caracteres eliminados");
        } catch (Exception e) {
            Log.e("CaracterDAO", "Error limpiando caracteres", e);
        }
    }

}