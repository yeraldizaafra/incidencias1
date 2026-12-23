package com.incidentia.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteConstraintException;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.UUID;

public class MainActivity extends Activity {
    private static final int NAVY=Color.rgb(16,40,63), TEAL=Color.rgb(0,119,115),
        BG=Color.rgb(243,246,250), WHITE=Color.WHITE, INK=Color.rgb(25,43,62),
        MUTED=Color.rgb(88,107,125), BORDER=Color.rgb(216,225,232),
        LIGHTTEAL=Color.rgb(226,246,242), RED=Color.rgb(174,42,55);
    private static final int GALLERY=501,CAMERA=502;
    private Database db;
    private Database.User user;
    private SharedPreferences prefs;
    private LinearLayout root,content;
    private String screen="login", filter="Todos", query="";
    private long detailId=-1, editingId=-1;
    private String draftPhoto=null, originalPhoto=null;
    private ImageView photoPreview;
    private TextView photoStatus;
    private Button removePhoto;
    private EditText draftTitle,draftDescription,draftLocation;
    private Spinner draftCategory,draftPriority;
    private ScrollView scroll;
    private boolean changingScreen=false;

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        getWindow().setStatusBarColor(NAVY);
        getWindow().setNavigationBarColor(WHITE);
        db=new Database(this);prefs=getSharedPreferences("sesion",MODE_PRIVATE);
        user=db.getUser(prefs.getLong("usuario_id",-1));
        if(user==null){showLogin();return;}
        if(saved!=null && "form".equals(saved.getString("screen"))) {
            editingId=saved.getLong("editingId",-1);
            Database.Incident in=editingId>0?db.find(user,editingId):null;
            if(editingId<0||db.canEdit(user,in)){
                showForm(in);
                draftTitle.setText(saved.getString("draftTitle",""));
                draftDescription.setText(saved.getString("draftDescription",""));
                draftLocation.setText(saved.getString("draftLocation",""));
                draftCategory.setSelection(saved.getInt("draftCategory",0));
                draftPriority.setSelection(saved.getInt("draftPriority",1));
                draftPhoto=saved.getString("draftPhoto"); refreshPhoto();
                return;
            }
        }
        if(saved!=null&&"detail".equals(saved.getString("screen"))){showDetail(saved.getLong("detailId",-1));return;}
        showDashboard();
    }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putString("screen",screen);b.putLong("detailId",detailId);
        if("form".equals(screen)&&draftTitle!=null){
            b.putLong("editingId",editingId);b.putString("draftTitle",value(draftTitle));b.putString("draftDescription",value(draftDescription));
            b.putString("draftLocation",value(draftLocation));b.putInt("draftCategory",draftCategory.getSelectedItemPosition());
            b.putInt("draftPriority",draftPriority.getSelectedItemPosition());b.putString("draftPhoto",draftPhoto);
        }
    }
    @Override protected void onDestroy(){if(db!=null)db.close();super.onDestroy();}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius,int line){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));
        if(line!=0)d.setStroke(dp(1),line);return d;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void padx(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(true);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return t;
    }
    private void add(LinearLayout parent,View view,int top){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);parent.addView(view,lp);
    }
    private void weighted(LinearLayout r,View view,float weight,int left){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,weight);p.leftMargin=dp(left);r.addView(view,p);
    }
    private TextView tag(String s,int fg,int bg){
        TextView t=text(s,12,fg,true);padx(t,10,5);t.setBackground(shape(bg,20,0));return t;
    }
    private Button button(String s,boolean primary,Runnable run){
        Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(15);b.setTypeface(null,Typeface.BOLD);
        b.setTextColor(primary?WHITE:TEAL);b.setBackground(shape(primary?TEAL:WHITE,12,primary?0:BORDER));
        b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setPadding(dp(12),dp(10),dp(12),dp(10));b.setOnClickListener(v->run.run());return b;
    }
    private Button danger(String s,Runnable run){
        Button b=button(s,false,run);b.setTextColor(RED);b.setBackground(shape(Color.rgb(255,245,245),12,Color.rgb(241,206,210)));return b;
    }
    private EditText field(String hint,int type){
        EditText e=new EditText(this);e.setTextSize(15);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setHint(hint);e.setInputType(type);
        e.setBackground(shape(WHITE,12,BORDER));e.setPadding(dp(14),dp(12),dp(14),dp(12));e.setMinHeight(dp(52));
        if((type&InputType.TYPE_TEXT_FLAG_MULTI_LINE)==0)e.setSingleLine(true);
        return e;
    }
    private String value(EditText e){return e.getText().toString().trim();}
    private EditText labeled(LinearLayout p,String label,String hint,int type){
        add(p,text(label,13,INK,true),12);EditText e=field(hint,type);add(p,e,5);return e;
    }
    private Spinner spinner(ArrayList<?> options){
        Spinner s=new Spinner(this,Spinner.MODE_DROPDOWN);
        ArrayAdapter<Object> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,new ArrayList<Object>(options));
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);
        s.setBackground(shape(WHITE,12,BORDER));s.setPadding(dp(12),0,dp(10),0);s.setMinimumHeight(dp(50));return s;
    }
    private Spinner spinner(String[] options){ArrayList<String> a=new ArrayList<>();for(String s:options)a.add(s);return spinner(a);}
    private void select(Spinner s,String[] items,String match){for(int i=0;i<items.length;i++)if(items[i].equals(match)){s.setSelection(i);return;}}
    private LinearLayout card(){
        LinearLayout c=column();padx(c,16,15);c.setBackground(shape(WHITE,16,BORDER));return c;
    }
    private void notify(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    private void title(String name,String subtitle){
        add(content,text(name,27,INK,true),0);if(subtitle!=null)add(content,text(subtitle,14,MUTED,false),4);
    }
    private void scaffold(String name,boolean nav,String page){
        changingScreen=true;screen=page;
        root=column();root.setBackgroundColor(BG);
        LinearLayout header=row();header.setBackgroundColor(NAVY);header.setPadding(dp(18),dp(14),dp(18),dp(14));
        TextView brand=text("▣",27,Color.rgb(106,222,202),true);
        header.addView(brand,new LinearLayout.LayoutParams(dp(38),-2));
        LinearLayout h=column();h.addView(text("Incidentia",21,WHITE,true));h.addView(text(name,12,Color.rgb(181,211,224),false));weighted(header,h,1,0);
        if(user!=null){TextView role=tag(user.isAdmin()?"ADMIN":"REPORTANTE",WHITE,Color.rgb(42,69,88));header.addView(role);}
        root.addView(header);
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);
        content=column();content.setPadding(dp(18),dp(22),dp(18),dp(24));
        scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(nav&&user!=null){
            LinearLayout bar=row();bar.setBackgroundColor(WHITE);padx(bar,5,8);
            navItem(bar,"⌂","Inicio","dashboard",()->showDashboard());
            navItem(bar,"☷","Reportes","list",()->{filter="Todos";query="";showList();});
            navItem(bar,"●","Perfil","profile",()->showProfile());
            root.addView(bar);
        }
        setContentView(root);changingScreen=false;
    }
    private void navItem(LinearLayout bar,String symbol,String label,String target,Runnable action){
        LinearLayout item=column();item.setGravity(Gravity.CENTER);item.setPadding(dp(3),dp(4),dp(3),dp(4));
        boolean active=screen.equals(target);int fg=active?TEAL:MUTED;
        item.addView(text(symbol,22,fg,true));item.addView(text(label,12,fg,active));
        item.setBackground(shape(active?LIGHTTEAL:WHITE,12,0));item.setContentDescription(label);item.setOnClickListener(v->action.run());
        weighted(bar,item,1,4);
    }
    private void showLogin(){
        scaffold("Gestión de reportes",false,"login");
        title("Bienvenido","Registra, organiza y da seguimiento a tus incidencias.");
        LinearLayout login=card();add(content,login,22);
        add(login,text("Iniciar sesión",20,INK,true),0);
        EditText email=labeled(login,"Correo electrónico","nombre@correo.com",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText pass=labeled(login,"Contraseña","Introduce tu contraseña",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        add(login,button("Ingresar",true,()->{
            if(value(email).isEmpty()||pass.getText().length()==0){notify("Completa ambos campos.");return;}
            Database.User u=db.login(value(email),pass.getText().toString());
            if(u==null){notify("Correo o contraseña incorrectos.");return;}
            user=u;prefs.edit().putLong("usuario_id",u.id).apply();showDashboard();
        }),18);
        add(login,button("Crear una cuenta",false,()->showRegister()),9);
        LinearLayout demo=card();demo.setBackground(shape(LIGHTTEAL,16,0));add(content,demo,18);
        add(demo,text("Acceso de demostración",15,TEAL,true),0);
        add(demo,text("Administrador: admin@incidentia.local\nClave: Admin2026!\n\nReportante: usuario@incidentia.local\nClave: Usuario2026!",14,INK,false),8);
        add(demo,text("Cambia las claves desde Perfil antes de usar datos reales.",12,MUTED,false),8);
    }
    private void showRegister(){
        scaffold("Nueva cuenta",false,"register");
        title("Crear cuenta","Tu cuenta tendrá acceso como reportante.");
        LinearLayout c=card();add(content,c,18);
        EditText name=labeled(c,"Nombre completo","Ej. María Torres",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText email=labeled(c,"Correo electrónico","nombre@correo.com",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText pass=labeled(c,"Contraseña","Mínimo 8 caracteres",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText confirm=labeled(c,"Confirmar contraseña","Repite la contraseña",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        add(c,button("Registrarme",true,()->{
            String n=value(name),e=value(email),p=pass.getText().toString();
            if(n.length()<3){name.setError("Escribe tu nombre.");return;}
            if(!Patterns.EMAIL_ADDRESS.matcher(e).matches()){email.setError("Correo no válido.");return;}
            if(p.length()<8){pass.setError("Mínimo 8 caracteres.");return;}
            if(!p.equals(confirm.getText().toString())){confirm.setError("Las contraseñas no coinciden.");return;}
            try{long id=db.register(n,e,p);user=db.getUser(id);prefs.edit().putLong("usuario_id",id).apply();notify("Cuenta creada.");showDashboard();}
            catch(SQLiteConstraintException ex){email.setError("Este correo ya está registrado.");}
        }),18);
        add(c,button("Volver a iniciar sesión",false,()->showLogin()),9);
    }
    private int stateFG(String state){return "Resuelta".equals(state)?Color.rgb(0,104,86):"En atención".equals(state)?Color.rgb(24,71,151):Color.rgb(125,77,9);}
    private int stateBG(String state){return "Resuelta".equals(state)?Color.rgb(224,245,233):"En atención".equals(state)?Color.rgb(228,238,255):Color.rgb(255,241,210);}
    private String code(long id){return String.format(java.util.Locale.ROOT,"INC-%04d",id);}
    private void metric(LinearLayout r,String title,int count,int fg,int bg,int gap,Runnable action){
        LinearLayout c=column();padx(c,13,12);c.setBackground(shape(bg,14,0));c.setOnClickListener(v->action.run());
        add(c,text(String.valueOf(count),30,fg,true),0);add(c,text(title,13,fg,true),3);weighted(r,c,1,gap);
    }
    private void openFiltered(String f){filter=f;query="";showList();}
    private void showDashboard(){
        scaffold("Panel de control",true,"dashboard");
        title("Hola, "+user.name.split(" ")[0],"Consulta el estado de "+(user.isAdmin()?"todos los reportes.":"tus reportes."));
        LinearLayout hero=column();padx(hero,18,17);hero.setBackground(shape(NAVY,18,0));add(content,hero,18);
        add(hero,text("REPORTAR INCIDENCIA",12,Color.rgb(127,218,205),true),0);
        add(hero,text("¿Detectaste un problema?",22,WHITE,true),5);
        add(hero,text("Registra el lugar, la prioridad y adjunta una evidencia.",14,Color.rgb(199,218,230),false),5);
        add(hero,button("+ Nuevo reporte",true,()->showForm(null)),13);
        ArrayList<Database.Incident> items=db.list(user,"","Todos");
        int p=0,a=0,r=0;for(Database.Incident x:items){if("Pendiente".equals(x.state))p++;else if("En atención".equals(x.state))a++;else if("Resuelta".equals(x.state))r++;}
        add(content,text("Resumen de reportes",19,INK,true),24);
        LinearLayout top=row();add(content,top,10);
        metric(top,"Total",items.size(),NAVY,Color.rgb(224,231,240),0,()->openFiltered("Todos"));
        metric(top,"Pendientes",p,stateFG("Pendiente"),stateBG("Pendiente"),9,()->openFiltered("Pendiente"));
        LinearLayout bottom=row();add(content,bottom,9);
        metric(bottom,"En atención",a,stateFG("En atención"),stateBG("En atención"),0,()->openFiltered("En atención"));
        metric(bottom,"Resueltas",r,stateFG("Resuelta"),stateBG("Resuelta"),9,()->openFiltered("Resuelta"));
        add(content,text("Últimos reportes",19,INK,true),24);
        if(items.isEmpty())empty(content,"Aún no tienes reportes","Registra tu primera incidencia para comenzar.");
        for(int i=0;i<Math.min(3,items.size());i++)incidentCard(content,items.get(i));
        if(!items.isEmpty())add(content,button("Ver todos los reportes",false,()->openFiltered("Todos")),12);
    }
    private void empty(LinearLayout parent,String top,String sub){
        LinearLayout c=card();add(parent,c,12);add(c,text(top,16,INK,true),0);add(c,text(sub,14,MUTED,false),5);
    }
    private void incidentCard(LinearLayout parent,Database.Incident x){
        LinearLayout c=card();add(parent,c,10);
        LinearLayout line=row();
        TextView id=text(code(x.id),12,MUTED,true);weighted(line,id,1,0);line.addView(tag(x.state,stateFG(x.state),stateBG(x.state)));add(c,line,0);
        add(c,text(x.title,17,INK,true),9);add(c,text(x.category+"  ·  "+x.location,13,MUTED,false),5);
        LinearLayout footer=row();TextView pr=text("Prioridad: "+x.priority,13,("Alta".equals(x.priority)||"Crítica".equals(x.priority))?RED:INK,true);
        weighted(footer,pr,1,0);footer.addView(text("Ver detalle  ›",13,TEAL,true));add(c,footer,11);
        if(user.isAdmin())add(c,text("Reportante: "+x.owner,12,MUTED,false),7);
        c.setOnClickListener(v->showDetail(x.id));c.setFocusable(true);c.setContentDescription("Ver "+x.title);
    }
    private void showList(){
        scaffold("Registro y seguimiento",true,"list");
        title("Reportes","Consulta incidencias y su estado actual.");
        add(content,button("+ Crear incidencia",true,()->showForm(null)),16);
        EditText search=field("Buscar por título, lugar o categoría",InputType.TYPE_CLASS_TEXT);search.setText(query);add(content,search,12);
        Spinner s=spinner(new String[]{"Todos","Pendiente","En atención","Resuelta"});select(s,new String[]{"Todos","Pendiente","En atención","Resuelta"},filter);add(content,s,9);
        TextView count=text("",13,MUTED,true);add(content,count,15);
        LinearLayout list=column();add(content,list,0);
        Runnable update=()->{
            if(!"list".equals(screen))return;
            ArrayList<Database.Incident> found=db.list(user,query,filter);count.setText(found.size()+" reporte"+(found.size()==1?"":"s")+" encontrado"+(found.size()==1?"":"s"));list.removeAllViews();
            if(found.isEmpty())empty(list,"Sin resultados","Prueba otra búsqueda o registra un nuevo reporte.");
            else for(Database.Incident x:found)incidentCard(list,x);
        };
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence a,int b,int c,int d){}public void onTextChanged(CharSequence a,int b,int c,int d){query=a.toString();update.run();}public void afterTextChanged(Editable e){}});
        s.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            @Override public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){filter=String.valueOf(s.getSelectedItem());update.run();}
            @Override public void onNothingSelected(android.widget.AdapterView<?> a){}
        });update.run();
    }
    private void info(LinearLayout p,String label,String val){add(p,text(label,12,MUTED,true),12);add(p,text(val,15,INK,false),3);}
    private void showDetail(long id){
        Database.Incident x=db.find(user,id);if(x==null){notify("Reporte no disponible.");showList();return;}
        detailId=id;scaffold(code(id),false,"detail");
        add(content,button("‹ Volver a reportes",false,()->showList()),0);
        add(content,text(x.title,26,INK,true),16);
        LinearLayout status=row();status.addView(tag(x.state,stateFG(x.state),stateBG(x.state)));add(content,status,8);
        LinearLayout c=card();add(content,c,15);
        add(c,text("Información de la incidencia",18,INK,true),0);
        info(c,"Descripción",x.description);info(c,"Categoría",x.category);info(c,"Ubicación",x.location);info(c,"Prioridad",x.priority);
        info(c,"Reportante",x.owner);info(c,"Fecha de registro",x.created);info(c,"Última actualización",x.updated);
        if(x.photo!=null){LinearLayout imageCard=card();add(content,imageCard,12);add(imageCard,text("Evidencia fotográfica",17,INK,true),0);
            ImageView img=new ImageView(this);img.setScaleType(ImageView.ScaleType.FIT_CENTER);img.setAdjustViewBounds(true);img.setMaxHeight(dp(320));img.setBackground(shape(BG,8,0));
            if(setImage(img,x.photo)){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(225));lp.topMargin=dp(12);imageCard.addView(img,lp);img.setOnClickListener(v->showFullImage(x.photo));img.setContentDescription("Abrir evidencia fotográfica");}
            else add(imageCard,text("La imagen ya no está disponible.",14,MUTED,false),9);
        }
        if(user.isAdmin())add(content,button("Cambiar estado",true,()->stateDialog(x)),13);
        if(db.canEdit(user,x)){
            add(content,button("Editar reporte",false,()->showForm(x)),9);
            add(content,danger("Eliminar reporte",()->new AlertDialog.Builder(this).setTitle("Eliminar "+code(x.id)).setMessage("Se eliminará el reporte y su historial de manera permanente.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{
                if(db.delete(user,x.id)){deletePhoto(x.photo);notify("Reporte eliminado.");showList();}else notify("No tienes permiso para eliminarlo.");
            }).show()),9);
        }
        add(content,text("Historial de estados",19,INK,true),24);
        for(Database.History h:db.history(user,id)){
            LinearLayout hist=card();add(content,hist,9);
            add(hist,text((h.before==null?"Registro inicial":h.before+" → "+h.after),15,INK,true),0);
            add(hist,text(h.after+"  ·  "+h.person,13,stateFG(h.after),true),4);
            if(!h.note.isEmpty())add(hist,text(h.note,14,INK,false),6);
            add(hist,text(h.date,12,MUTED,false),5);
        }
    }
    private void stateDialog(Database.Incident x){
        LinearLayout p=column();padx(p,20,12);add(p,text("Estado actual: "+x.state,14,MUTED,false),0);
        Spinner state=spinner(Database.STATES);select(state,Database.STATES,x.state);add(p,state,12);
        EditText note=labeled(p,"Observación (opcional)","Ej. Se asignó al área técnica",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        note.setMinLines(2);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Actualizar estado").setView(p).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(z->{
            String next=String.valueOf(state.getSelectedItem());
            if(next.equals(x.state)){notify("Selecciona un estado diferente.");return;}
            if(db.changeState(user,x.id,next,value(note))){d.dismiss();notify("Estado actualizado.");showDetail(x.id);}else notify("No se pudo actualizar.");
        }));d.show();
    }
    private void showForm(Database.Incident x){
        if(x!=null&&!db.canEdit(user,x)){notify("No tienes permiso para editar este reporte.");showDetail(x.id);return;}
        editingId=x==null?-1:x.id;originalPhoto=x==null?null:x.photo;draftPhoto=originalPhoto;
        scaffold(x==null?"Nuevo reporte":code(x.id),false,"form");
        title(x==null?"Registrar incidencia":"Editar incidencia","Completa los datos para facilitar su atención.");
        LinearLayout c=card();add(content,c,17);
        draftTitle=labeled(c,"Título *","Ej. Fuga de agua en el patio",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        draftDescription=labeled(c,"Descripción *","Describe qué ocurrió y qué se necesita.",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        draftDescription.setMinLines(4);draftDescription.setGravity(Gravity.TOP|Gravity.START);
        draftLocation=labeled(c,"Ubicación *","Ej. Área de informática, primer piso",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        ArrayList<Database.Category> categories=db.categories();
        add(c,text("Categoría *",13,INK,true),12);draftCategory=spinner(categories);add(c,draftCategory,5);
        add(c,text("Prioridad *",13,INK,true),12);draftPriority=spinner(Database.PRIORITIES);add(c,draftPriority,5);draftPriority.setSelection(1);
        if(x!=null){
            draftTitle.setText(x.title);draftDescription.setText(x.description);draftLocation.setText(x.location);
            for(int i=0;i<categories.size();i++)if(categories.get(i).id==x.categoryId)draftCategory.setSelection(i);
            select(draftPriority,Database.PRIORITIES,x.priority);
        }
        LinearLayout picture=card();add(content,picture,12);
        add(picture,text("Evidencia fotográfica",18,INK,true),0);add(picture,text("Opcional. Selecciona una imagen o toma una foto.",13,MUTED,false),5);
        photoPreview=new ImageView(this);photoPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);photoPreview.setBackground(shape(BG,10,0));
        LinearLayout.LayoutParams imgParams=new LinearLayout.LayoutParams(-1,dp(170));imgParams.topMargin=dp(10);picture.addView(photoPreview,imgParams);
        photoStatus=text("Sin fotografía adjunta",13,MUTED,false);add(picture,photoStatus,8);
        LinearLayout actions=row();weighted(actions,button("Galería",false,()->pickPhoto()),1,0);weighted(actions,button("Cámara",false,()->takePhoto()),1,8);add(picture,actions,11);
        removePhoto=danger("Quitar fotografía",()->{replaceDraftPhoto(null);refreshPhoto();});add(picture,removePhoto,8);refreshPhoto();
        add(content,button(x==null?"Guardar reporte":"Guardar cambios",true,()->saveForm()),17);
        add(content,button("Cancelar",false,()->confirmCancel()),9);
    }
    private void saveForm(){
        String t=value(draftTitle),d=value(draftDescription),l=value(draftLocation);
        if(t.length()<4){draftTitle.setError("Escribe un título de al menos 4 caracteres.");draftTitle.requestFocus();return;}
        if(d.length()<8){draftDescription.setError("Describe la incidencia con al menos 8 caracteres.");draftDescription.requestFocus();return;}
        if(l.length()<2){draftLocation.setError("Indica la ubicación.");draftLocation.requestFocus();return;}
        Database.Category category=(Database.Category)draftCategory.getSelectedItem();
        String priority=String.valueOf(draftPriority.getSelectedItem());
        long id=editingId;
        try{
            if(id<0)id=db.create(user,category.id,t,d,l,priority,draftPhoto);
            else if(!db.update(user,id,category.id,t,d,l,priority,draftPhoto)){notify("No tienes permiso para editar.");return;}
            if(originalPhoto!=null&&!originalPhoto.equals(draftPhoto))deletePhoto(originalPhoto);
            draftPhoto=null;originalPhoto=null;
            notify("Incidencia guardada.");showDetail(id);
        }catch(Exception e){notify("No se pudo guardar el reporte. Intenta de nuevo.");}
    }
    private void confirmCancel(){
        new AlertDialog.Builder(this).setTitle("Salir del formulario").setMessage("Los cambios no guardados se perderán.")
            .setNegativeButton("Continuar editando",null).setPositiveButton("Salir",(a,b)->{
                if(draftPhoto!=null&&!draftPhoto.equals(originalPhoto))deletePhoto(draftPhoto);
                draftPhoto=null;originalPhoto=null;
                if(editingId>0)showDetail(editingId);else showList();
            }).show();
    }
    private File photoFile(String name){
        if(name==null||!name.matches("[a-zA-Z0-9-]+\\.jpg"))return null;
        File folder=new File(getFilesDir(),"evidencias");if(!folder.exists())folder.mkdirs();return new File(folder,name);
    }
    private void deletePhoto(String name){File f=photoFile(name);if(f!=null)f.delete();}
    private void replaceDraftPhoto(String next){if(draftPhoto!=null&&!draftPhoto.equals(originalPhoto)&&!draftPhoto.equals(next))deletePhoto(draftPhoto);draftPhoto=next;}
    private boolean setImage(ImageView image,String name){
        File f=photoFile(name);
        if(f==null||!f.isFile())return false;
        BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=1;Bitmap b=BitmapFactory.decodeFile(f.getAbsolutePath(),o);
        if(b==null)return false;image.setImageBitmap(b);return true;
    }
    private void showFullImage(String file){
        ImageView img=new ImageView(this);img.setAdjustViewBounds(true);img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if(!setImage(img,file)){notify("Imagen no disponible.");return;}
        new AlertDialog.Builder(this).setTitle("Evidencia fotográfica").setView(img).setPositiveButton("Cerrar",null).show();
    }
    private void refreshPhoto(){
        if(photoPreview==null)return;
        boolean has=draftPhoto!=null&&setImage(photoPreview,draftPhoto);
        photoPreview.setVisibility(has?View.VISIBLE:View.GONE);
        if(!has)photoPreview.setImageDrawable(null);
        photoStatus.setText(has?"Fotografía adjunta":"Sin fotografía adjunta");removePhoto.setVisibility(draftPhoto!=null?View.VISIBLE:View.GONE);
    }
    private void pickPhoto(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);
        try{startActivityForResult(i,GALLERY);}catch(Exception ex){notify("No hay un selector de archivos disponible.");}
    }
    private void takePhoto(){
        try{startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE),CAMERA);}catch(Exception ex){notify("La cámara no está disponible.");}
    }
    private String storeBitmap(Bitmap bitmap)throws Exception{
        int max=1280,w=bitmap.getWidth(),h=bitmap.getHeight();float factor=Math.min(1f,(float)max/Math.max(w,h));
        Bitmap scaled=factor<1?Bitmap.createScaledBitmap(bitmap,Math.max(1,(int)(w*factor)),Math.max(1,(int)(h*factor)),true):bitmap;
        String name=UUID.randomUUID().toString()+".jpg";File f=photoFile(name);
        try(FileOutputStream out=new FileOutputStream(f)){if(!scaled.compress(Bitmap.CompressFormat.JPEG,85,out))throw new IllegalStateException("Imagen inválida");}
        catch(Exception e){if(f!=null)f.delete();throw e;}
        finally{if(scaled!=bitmap)scaled.recycle();}
        return name;
    }
    private Bitmap loadUri(android.net.Uri uri)throws Exception{
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
        try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,o);}
        if(o.outWidth<=0||o.outHeight<=0)throw new IllegalArgumentException("Imagen inválida");
        o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1600)o.inSampleSize*=2;o.inJustDecodeBounds=false;
        try(InputStream in=getContentResolver().openInputStream(uri)){Bitmap b=BitmapFactory.decodeStream(in,null,o);if(b==null)throw new IllegalArgumentException("Imagen no compatible");return b;}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK||data==null)return;
        if(request==503&&user!=null){writeCsv(data.getData());return;}
        if(!"form".equals(screen))return;
        Bitmap b=null;
        try{
            if(request==GALLERY&&data.getData()!=null)b=loadUri(data.getData());
            else if(request==CAMERA&&data.getExtras()!=null){Object v=data.getExtras().get("data");if(v instanceof Bitmap)b=(Bitmap)v;}
            if(b==null){notify("No se recibió una imagen.");return;}
            replaceDraftPhoto(storeBitmap(b));refreshPhoto();notify("Fotografía adjuntada.");
        }catch(Exception e){notify("No se pudo abrir la fotografía.");}
        finally{if(b!=null)b.recycle();}
    }
    private void showProfile(){
        scaffold("Mi cuenta",true,"profile");title("Perfil","Administra tu cuenta de Incidentia.");
        LinearLayout c=card();add(content,c,18);
        add(c,text(user.name,22,INK,true),0);add(c,text(user.email,14,MUTED,false),5);
        info(c,"Rol",user.isAdmin()?"Administrador: gestiona todos los reportes y sus estados.":"Reportante: registra y consulta sus propios reportes; puede editar o eliminar mientras estén pendientes.");
        add(c,button("Cambiar contraseña",false,()->passwordDialog()),16);
        add(c,button("Exportar reportes a CSV",false,()->exportCsv()),9);
        add(content,danger("Cerrar sesión",()->new AlertDialog.Builder(this).setTitle("Cerrar sesión").setMessage("¿Deseas salir de tu cuenta?")
            .setNegativeButton("Cancelar",null).setPositiveButton("Salir",(d,w)->{prefs.edit().clear().apply();user=null;showLogin();}).show()),16);
        LinearLayout about=card();add(content,about,17);add(about,text("Almacenamiento local",16,INK,true),0);
        add(about,text("Los reportes, usuarios e historial se guardan en SQLite en este dispositivo. No se sincronizan con otros teléfonos.",14,MUTED,false),6);
    }
    private void passwordDialog(){
        LinearLayout p=column();padx(p,20,10);
        int type=InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD;
        EditText current=labeled(p,"Contraseña actual","Contraseña actual",type);
        EditText next=labeled(p,"Nueva contraseña","Mínimo 8 caracteres",type);
        EditText confirmation=labeled(p,"Confirmar contraseña","Repite la nueva contraseña",type);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("Cambiar contraseña").setView(p).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(z->{
            String n=next.getText().toString();if(n.length()<8){next.setError("Mínimo 8 caracteres.");return;}
            if(!n.equals(confirmation.getText().toString())){confirmation.setError("Las contraseñas no coinciden.");return;}
            if(!db.changePassword(user,current.getText().toString(),n)){current.setError("Contraseña incorrecta.");return;}
            d.dismiss();notify("Contraseña actualizada.");
        }));d.show();
    }
    private void exportCsv(){
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("text/csv");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"reportes_incidentia.csv");
        try{startActivityForResult(i,503);}catch(Exception ex){notify("No hay un gestor de archivos disponible.");}
    }
    private String csv(String v){
        if(v==null)v="";String trimmed=v.trim();if(!trimmed.isEmpty()&&"=+@-".indexOf(trimmed.charAt(0))>=0)v="'"+v;return "\""+v.replace("\"","\"\"")+"\"";
    }
    private void writeCsv(android.net.Uri uri){
        if(uri==null)return;
        try(java.io.OutputStream out=getContentResolver().openOutputStream(uri)){
            if(out==null)throw new IllegalStateException("Archivo no disponible");
            StringBuilder s=new StringBuilder("\uFEFFID;Título;Categoría;Ubicación;Prioridad;Estado;Reportante;Registro;Actualización;Descripción\r\n");
            for(Database.Incident x:db.list(user,"","Todos")){
                String[] values={code(x.id),x.title,x.category,x.location,x.priority,x.state,x.owner,x.created,x.updated,x.description};
                for(int i=0;i<values.length;i++){if(i>0)s.append(';');s.append(csv(values[i]));}s.append("\r\n");
            }
            out.write(s.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));notify("Reportes exportados correctamente.");
        }catch(Exception e){notify("No se pudo exportar el archivo.");}
    }
    @Override public void onBackPressed(){
        switch(screen){
            case "form":confirmCancel();break;
            case "detail":showList();break;
            case "register":showLogin();break;
            case "list":case "profile":showDashboard();break;
            default:super.onBackPressed();
        }
    }
}
