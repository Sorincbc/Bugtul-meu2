package ro.bugetulmeu.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.text.*;
import java.math.*;

public class MainActivity extends Activity {
    LinearLayout root;
    JSONObject data;
    android.content.SharedPreferences prefs;

    String today() {
        return new SimpleDateFormat("yyyy-MM-dd",
            Locale.US).format(new Date());
    }

    public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("buget", MODE_PRIVATE);
        try {
            data = new JSONObject(prefs.getString("data",
                "{\"accounts\":{\"Numerar\":0,\"Card\":0,\"Economii\":0},\"categories\":{\"Alimentatie\":[\"Supermarket\",\"Restaurant\"],\"Masina\":[\"Combustibil\",\"Reparatii\"],\"Locuinta\":[\"Curent\",\"Apa\",\"Gaze\"],\"Venituri\":[\"Salariu\",\"Chirie\"],\"Diverse\":[\"Altele\"]},\"transactions\":[]}"));
        } catch(Exception e) {
            throw new IllegalStateException(e);
        }
        home();
    }

    JSONObject accounts() {
        return data.optJSONObject("accounts");
    }

    JSONObject categories() {
        return data.optJSONObject("categories");
    }

    JSONArray transactions() {
        return data.optJSONArray("transactions");
    }

    void save() {
        prefs.edit().putString("data", data.toString()).commit();
    }

    ArrayList<String> keys(JSONObject o) {
        ArrayList<String> a = new ArrayList<>();
        Iterator<String> i = o.keys();
        while(i.hasNext()) a.add(i.next());
        return a;
    }

    String money(long v) {
        return String.format(new Locale("ro","RO"),
            "%.2f lei", v / 100.0);
    }

    long amount(EditText e) {
        return new BigDecimal(e.getText().toString()
            .trim().replace(",","."))
            .setScale(2, RoundingMode.UNNECESSARY)
            .movePointRight(2).longValueExact();
    }

    void screen(String title) {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(24,32,24,32);
        root.setBackgroundColor(Color.rgb(245,247,250));
        scroll.addView(root);
        setContentView(scroll);
        text(title,26);
    }

    void text(String s,int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.rgb(25,40,55));
        t.setPadding(8,14,8,14);
        root.addView(t);
    }

    void button(String s,Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(
            android.content.res.ColorStateList
            .valueOf(Color.rgb(28,105,125)));
        root.addView(b);
        b.setOnClickListener(v -> r.run());
    }

    EditText field(String hint,boolean numeric) {
        EditText e = new EditText(this);
        e.setHint(hint);
        if(numeric) e.setInputType(8194);
        root.addView(e);
        return e;
    }

    Spinner spinner(List<String> list) {
        Spinner s = new Spinner(this);
        fill(s,list);
        root.addView(s);
        return s;
    }

    void fill(Spinner s,List<String> list) {
        ArrayAdapter<String> a = new ArrayAdapter<>(
            this,android.R.layout.simple_spinner_item,list);
        a.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(a);
    }

    String selected(Spinner s) {
        return s.getSelectedItem()==null ? "" :
            s.getSelectedItem().toString();
    }

    void message(String s) {
        Toast.makeText(this,s,Toast.LENGTH_LONG).show();
    }

    void home() {
        screen("Bugetul meu");
        text(today(),16);
        long total=0,in=0,out=0;
        for(String a:keys(accounts()))
            total+=accounts().optLong(a);
        for(int i=0;i<transactions().length();i++) {
            JSONObject t=transactions().optJSONObject(i);
            if(today().equals(t.optString("date"))) {
                if(t.optString("type").equals("in"))
                    in+=t.optLong("amount");
                if(t.optString("type").equals("out"))
                    out+=t.optLong("amount");
            }
        }
        text("Sold total: "+money(total),24);
        text("Incasari astazi: "+money(in),18);
        text("Cheltuieli astazi: "+money(out),18);
        button("+ Adauga incasare",()->transaction(true));
        button("- Adauga cheltuiala",()->transaction(false));
        button("Conturile mele",()->accountScreen());
        button("Categorii si subcategorii",()->categoryScreen());
        button("Istoric tranzactii",()->history());
    }

    void transaction(boolean income) {
        screen(income?"Adauga incasare":"Adauga cheltuiala");
        EditText sum=field("Suma in lei",true);
        text("Cont",16);
        Spinner account=spinner(keys(accounts()));
        text("Categorie",16);
        Spinner cat=spinner(keys(categories()));
        text("Subcategorie",16);
        Spinner sub=spinner(new ArrayList<>());
        cat.setOnItemSelectedListener(
            new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,
                android.view.View v,int pos,long id){
                ArrayList<String> a=new ArrayList<>();
                JSONArray arr=categories()
                    .optJSONArray(selected(cat));
                if(arr!=null)
                    for(int i=0;i<arr.length();i++)
                        a.add(arr.optString(i));
                fill(sub,a);
            }
        });
        EditText note=field("Observatii",false);
        button("Salveaza tranzactia",()->{
            try {
                long n=amount(sum);
                if(n<=0) throw new Exception();
                String a=selected(account);
                JSONObject t=new JSONObject();
                t.put("date",today());
                t.put("type",income?"in":"out");
                t.put("amount",n);
                t.put("account",a);
                t.put("category",selected(cat));
                t.put("subcategory",selected(sub));
                t.put("note",note.getText().toString());
                accounts().put(a,accounts().optLong(a)
                    +(income?n:-n));
                transactions().put(t);
                save();
                home();
            } catch(Exception e){
                message("Introdu o suma valida.");
            }
        });
        button("Inapoi",()->home());
    }

    void accountScreen(){
        screen("Conturile mele");
        for(String a:keys(accounts()))
            text(a+": "+money(accounts().optLong(a)),20);
        button("+ Adauga cont",()->{
            screen("Cont nou");
            EditText name=field("Denumirea contului",false);
            EditText balance=field("Sold initial in lei",true);
            button("Salveaza",()->{
                try{
                    String n=name.getText().toString().trim();
                    if(n.isEmpty()||accounts().has(n))
                        throw new Exception();
                    accounts().put(n,
                        balance.getText().length()==0?
                        0:amount(balance));
                    save();
                    accountScreen();
                }catch(Exception e){
                    message("Verifica denumirea si soldul.");
                }
            });
            button("Inapoi",()->accountScreen());
        });
        button("Transfer intre conturi",()->transfer());
        button("Inapoi",()->home());
    }

    void transfer(){
        screen("Transfer intre conturi");
        text("Din contul",16);
        Spinner from=spinner(keys(accounts()));
        text("In contul",16);
        Spinner to=spinner(keys(accounts()));
        EditText sum=field("Suma in lei",true);
        button("Efectueaza transfer",()->{
            try{
                long n=amount(sum);
                String a=selected(from),b=selected(to);
                if(n<=0||a.equals(b)) throw new Exception();
                JSONObject t=new JSONObject();
                t.put("date",today());
                t.put("type","transfer");
                t.put("amount",n);
                t.put("account",a);
                t.put("destination",b);
                accounts().put(a,accounts().optLong(a)-n);
                accounts().put(b,accounts().optLong(b)+n);
                transactions().put(t);
                save();
                accountScreen();
            }catch(Exception e){
                message("Verifica suma si conturile.");
            }
        });
        button("Inapoi",()->accountScreen());
    }

    void categoryScreen(){
        screen("Categorii si subcategorii");
        button("+ Adauga categorie",()->editCategory(0));
        button("+ Adauga subcategorie",()->editCategory(1));
        button("Modifica categorie",()->editCategory(2));
        button("Modifica subcategorie",()->editCategory(3));
        for(String c:keys(categories())){
            text(c,21);
            JSONArray a=categories().optJSONArray(c);
            for(int i=0;i<a.length();i++)
                text("    - "+a.optString(i),16);
        }
        button("Inapoi",()->home());
    }

    void editCategory(int mode){
        screen(mode==0?"Categorie noua":
            mode==1?"Subcategorie noua":
            mode==2?"Modifica categorie":
            "Modifica subcategorie");
        Spinner cat=mode==0?null:spinner(keys(categories()));
        Spinner sub=mode==3?spinner(new ArrayList<>()):null;
        if(mode==3){
            cat.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener(){
                public void onNothingSelected(AdapterView<?> p){}
                public void onItemSelected(AdapterView<?> p,
                    android.view.View v,int pos,long id){
                    ArrayList<String> a=new ArrayList<>();
                    JSONArray ar=categories()
                        .optJSONArray(selected(cat));
                    for(int i=0;i<ar.length();i++)
                        a.add(ar.optString(i));
                    fill(sub,a);
                }
            });
        }
        EditText name=field("Denumire",false);
        button("Salveaza",()->{
            try{
                String n=name.getText().toString().trim();
                if(n.isEmpty()) throw new Exception();
                if(mode==0){
                    if(categories().has(n)) throw new Exception();
                    categories().put(n,new JSONArray());
                }else{
                    String c=selected(cat);
                    JSONArray ar=categories().optJSONArray(c);
                    if(mode==1){
                        for(int i=0;i<ar.length();i++)
                            if(n.equals(ar.optString(i)))
                                throw new Exception();
                        ar.put(n);
                    }else if(mode==2){
                        if(categories().has(n)) throw new Exception();
                        categories().put(n,ar);
                        categories().remove(c);
                        for(int i=0;i<transactions().length();i++){
                            JSONObject t=transactions().optJSONObject(i);
                            if(c.equals(t.optString("category")))
                                t.put("category",n);
                        }
                    }else{
                        int p=sub.getSelectedItemPosition();
                        if(p<0) throw new Exception();
                        String old=ar.optString(p);
                        for(int i=0;i<ar.length();i++)
                            if(i!=p&&n.equals(ar.optString(i)))
                                throw new Exception();
                        ar.put(p,n);
                        for(int i=0;i<transactions().length();i++){
                            JSONObject t=transactions().optJSONObject(i);
                            if(c.equals(t.optString("category"))
                                &&old.equals(t.optString("subcategory")))
                                t.put("subcategory",n);
                        }
                    }
                }
                save();
                categoryScreen();
            }catch(Exception e){
                message("Verifica denumirea introdusa.");
            }
        });
        button("Inapoi",()->categoryScreen());
    }

    void history(){
        screen("Istoric tranzactii");
        for(int i=transactions().length()-1;i>=0;i--){
            JSONObject t=transactions().optJSONObject(i);
            String type=t.optString("type");
            text(t.optString("date")+" | "+
                (type.equals("in")?"+":type.equals("out")?"-":"")+
                money(t.optLong("amount")),20);
            text(type.equals("transfer")?
                t.optString("account")+" -> "+
                t.optString("destination"):
                t.optString("account")+" | "+
                t.optString("category")+" / "+
                t.optString("subcategory")+"\n"+
                t.optString("note"),16);
        }
        button("Inapoi",()->home());
    }
}
