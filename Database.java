package com.incidentia.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class Database extends SQLiteOpenHelper {
    static final String[] STATES = {"Pendiente","En atención","Resuelta"};
    static final String[] PRIORITIES = {"Baja","Media","Alta","Crítica"};
    static final String DB_NAME = "incidentia.db";
    private final Context context;
    Database(Context c) { super(c, DB_NAME, null, 1); context=c.getApplicationContext(); }
    @Override public void onConfigure(SQLiteDatabase db) { db.setForeignKeyConstraintsEnabled(true); }
    @Override public void onCreate(SQLiteDatabase db) {
        try (InputStream in = context.getAssets().open("schema.sql");
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096]; int n;
            while ((n=in.read(buffer))!=-1) out.write(buffer,0,n);
            String sql = out.toString("UTF-8");
            for (String statement : sql.split(";")) {
                String s=statement.trim();
                if (!s.isEmpty() && !s.startsWith("PRAGMA")) db.execSQL(s);
            }
        } catch (Exception ex) { throw new IllegalStateException("No se pudo crear la base de datos",ex); }
        long admin = insertUser(db, "Administrador", "admin@incidentia.local", "Admin2026!", "ADMIN");
        long user = insertUser(db, "Usuario de prueba", "usuario@incidentia.local", "Usuario2026!", "REPORTANTE");
        long first=insertIncident(db,user,1,"Luminaria del pasillo averiada","La luz no enciende desde el inicio de la jornada.","Pabellón A, pasillo", "Media",null);
        long second=insertIncident(db,user,2,"Computadora no inicia","El equipo se apaga antes de cargar el sistema.","Laboratorio 2","Alta",null);
        long third=insertIncident(db,user,4,"Fuga de agua corregida","Se detectó una fuga junto al lavadero.","Servicios generales","Baja",null);
        changeState(db,second,admin,"Pendiente","En atención","Asignado al personal técnico.");
        changeState(db,third,admin,"Pendiente","Resuelta","La fuga fue reparada.");
    }
    @Override public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion) {
        throw new IllegalStateException("No existe migración para esta versión");
    }
    static String now() { return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")); }
    static final class User {
        long id; String name,email,role;
        boolean isAdmin(){return "ADMIN".equals(role);}
    }
    static final class Category {
        long id; String name;
        @Override public String toString(){return name;}
    }
    static final class Incident {
        long id,ownerId,categoryId;
        String title,description,location,priority,state,photo,created,updated,category,owner;
    }
    static final class History {
        String before,after,note,date,person;
    }
    private static String get(Cursor c,String key){return c.getString(c.getColumnIndexOrThrow(key));}
    private static long number(Cursor c,String key){return c.getLong(c.getColumnIndexOrThrow(key));}
    private static String salt() {
        byte[] b=new byte[16]; new SecureRandom().nextBytes(b);
        return Base64.encodeToString(b,Base64.NO_WRAP);
    }
    private static String hash(String password,String salt) {
        PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),Base64.decode(salt,Base64.DEFAULT),120000,256);
        try { return Base64.encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(),Base64.NO_WRAP); }
        catch (Exception e) { throw new IllegalStateException("Error de seguridad",e); }
        finally {spec.clearPassword();}
    }
    private static long insertUser(SQLiteDatabase db,String name,String email,String password,String role) {
        String s=salt();
        ContentValues v=new ContentValues(); v.put("nombre",name);v.put("correo",email);v.put("salt",s);
        v.put("clave_hash",hash(password,s));v.put("rol",role);v.put("creado_en",now());
        return db.insertOrThrow("usuarios",null,v);
    }
    long register(String name,String email,String password) {return insertUser(getWritableDatabase(),name,email,password,"REPORTANTE");}
    private User readUser(Cursor c){
        User u=new User();u.id=number(c,"id");u.name=get(c,"nombre");u.email=get(c,"correo");u.role=get(c,"rol");return u;
    }
    User getUser(long id){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM usuarios WHERE id=?",new String[]{Long.toString(id)})){
            return c.moveToFirst()?readUser(c):null;
        }
    }
    User login(String email,String password){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM usuarios WHERE correo=? COLLATE NOCASE",new String[]{email})){
            if(!c.moveToFirst())return null;
            String calculated=hash(password,get(c,"salt"));
            return MessageDigest.isEqual(calculated.getBytes(StandardCharsets.UTF_8),get(c,"clave_hash").getBytes(StandardCharsets.UTF_8))?readUser(c):null;
        }
    }
    boolean changePassword(User user,String current,String next){
        if(login(user.email,current)==null)return false;
        String s=salt();ContentValues v=new ContentValues();v.put("salt",s);v.put("clave_hash",hash(next,s));
        return getWritableDatabase().update("usuarios",v,"id=?",new String[]{Long.toString(user.id)})==1;
    }
    ArrayList<Category> categories(){
        ArrayList<Category> result=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT id,nombre FROM categorias ORDER BY id",null)){
            while(c.moveToNext()){Category x=new Category();x.id=number(c,"id");x.name=get(c,"nombre");result.add(x);}
        }
        return result;
    }
    private static ContentValues incidentValues(long cat,String title,String description,String location,String priority,String photo){
        ContentValues v=new ContentValues();v.put("categoria_id",cat);v.put("titulo",title);v.put("descripcion",description);
        v.put("ubicacion",location);v.put("prioridad",priority);v.put("foto",photo);v.put("actualizado_en",now());return v;
    }
    private static void history(SQLiteDatabase db,long incident,long actor,String before,String after,String note){
        ContentValues v=new ContentValues();v.put("incidencia_id",incident);v.put("usuario_id",actor);v.put("estado_anterior",before);
        v.put("estado_nuevo",after);v.put("observacion",note);v.put("fecha",now());db.insertOrThrow("historial_estados",null,v);
    }
    private static long insertIncident(SQLiteDatabase db,long uid,long cat,String title,String description,String location,String priority,String photo){
        ContentValues v=incidentValues(cat,title,description,location,priority,photo);
        v.put("usuario_id",uid);v.put("estado","Pendiente");v.put("creado_en",now());long id=db.insertOrThrow("incidencias",null,v);
        history(db,id,uid,null,"Pendiente","Incidencia registrada.");
        return id;
    }
    long create(User user,long cat,String title,String description,String location,String priority,String photo){
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
        try{long id=insertIncident(db,user.id,cat,title,description,location,priority,photo);db.setTransactionSuccessful();return id;}
        finally{db.endTransaction();}
    }
    private static final String SELECT="SELECT i.*, c.nombre AS categoria, u.nombre AS reportante FROM incidencias i JOIN categorias c ON i.categoria_id=c.id JOIN usuarios u ON i.usuario_id=u.id";
    private Incident readIncident(Cursor c){
        Incident x=new Incident();x.id=number(c,"id");x.ownerId=number(c,"usuario_id");x.categoryId=number(c,"categoria_id");
        x.title=get(c,"titulo");x.description=get(c,"descripcion");x.location=get(c,"ubicacion");x.priority=get(c,"prioridad");x.state=get(c,"estado");x.photo=get(c,"foto");
        x.created=get(c,"creado_en");x.updated=get(c,"actualizado_en");x.category=get(c,"categoria");x.owner=get(c,"reportante");return x;
    }
    ArrayList<Incident> list(User user,String search,String state){
        StringBuilder sql=new StringBuilder(SELECT+" WHERE 1=1");ArrayList<String> args=new ArrayList<>();
        if(!user.isAdmin()){sql.append(" AND i.usuario_id=?");args.add(Long.toString(user.id));}
        if(state!=null&&!state.equals("Todos")){sql.append(" AND i.estado=?");args.add(state);}
        if(search!=null&&!search.trim().isEmpty()){
            sql.append(" AND (i.titulo LIKE ? OR i.descripcion LIKE ? OR i.ubicacion LIKE ? OR c.nombre LIKE ? OR u.nombre LIKE ?)");
            String q="%"+search.trim()+"%";for(int k=0;k<5;k++)args.add(q);
        }
        sql.append(" ORDER BY i.actualizado_en DESC, i.id DESC");ArrayList<Incident> result=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery(sql.toString(),args.toArray(new String[0]))){while(c.moveToNext())result.add(readIncident(c));}
        return result;
    }
    Incident find(User user,long id){
        String where=" WHERE i.id=?"+(user.isAdmin()?"":" AND i.usuario_id=?");
        String[] args=user.isAdmin()?new String[]{Long.toString(id)}:new String[]{Long.toString(id),Long.toString(user.id)};
        try(Cursor c=getReadableDatabase().rawQuery(SELECT+where,args)){return c.moveToFirst()?readIncident(c):null;}
    }
    boolean canEdit(User user,Incident x){return x!=null&&(user.isAdmin()||(x.ownerId==user.id&&"Pendiente".equals(x.state)));}
    boolean update(User user,long id,long cat,String title,String description,String location,String priority,String photo){
        Incident x=find(user,id);if(!canEdit(user,x))return false;
        return getWritableDatabase().update("incidencias",incidentValues(cat,title,description,location,priority,photo),"id=?",new String[]{Long.toString(id)})==1;
    }
    boolean delete(User user,long id){
        Incident x=find(user,id);if(!canEdit(user,x))return false;
        return getWritableDatabase().delete("incidencias","id=?",new String[]{Long.toString(id)})==1;
    }
    private static void changeState(SQLiteDatabase db,long id,long actor,String old,String next,String note){
        ContentValues v=new ContentValues();v.put("estado",next);v.put("actualizado_en",now());
        if(db.update("incidencias",v,"id=?",new String[]{Long.toString(id)})!=1)throw new IllegalStateException("Incidencia no encontrada");
        history(db,id,actor,old,next,note);
    }
    boolean changeState(User actor,long id,String next,String note){
        if(!actor.isAdmin())return false;
        Incident x=find(actor,id);
        if(x==null||x.state.equals(next))return false;
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
        try{changeState(db,id,actor.id,x.state,next,note);db.setTransactionSuccessful();return true;}
        finally{db.endTransaction();}
    }
    ArrayList<History> history(User user,long id){
        ArrayList<History> result=new ArrayList<>();if(find(user,id)==null)return result;
        try(Cursor c=getReadableDatabase().rawQuery("SELECT h.*, u.nombre AS persona FROM historial_estados h JOIN usuarios u ON u.id=h.usuario_id WHERE incidencia_id=? ORDER BY h.id DESC",new String[]{Long.toString(id)})){
            while(c.moveToNext()){History h=new History();h.before=get(c,"estado_anterior");h.after=get(c,"estado_nuevo");h.note=get(c,"observacion");h.date=get(c,"fecha");h.person=get(c,"persona");result.add(h);}
        }
        return result;
    }
}
