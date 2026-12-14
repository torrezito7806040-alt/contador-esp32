package bo.prueba.pasos;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    final int ink=0xff102b40, aqua=0xff007567, muted=0xff476078;
    LinearLayout box;
    TextView status, count, signal;
    Button reset;
    ScheduledExecutorService worker;
    int generation;
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    TextView label(String text,int size,int color,boolean bold,int gap){
        TextView t=new TextView(this);
        t.setText(text); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(gap),0,0);
        box.addView(t,-1,-2);
        return t;
    }
    Button button(String text,int bg,int fg){
        Button b=new Button(this);
        b.setAllCaps(false); b.setText(text); b.setTextColor(fg);
        GradientDrawable d=new GradientDrawable();
        d.setColor(bg); d.setCornerRadius(dp(16)); b.setBackground(d);
        LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,dp(54));
        l.topMargin=dp(14); box.addView(b,l); return b;
    }
    public void onCreate(Bundle saved){
        super.onCreate(saved);
        ScrollView root=new ScrollView(this);
        root.setBackgroundColor(0xfff4f8fb); root.setFillViewport(true);
        box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER); box.setPadding(dp(26),dp(46),dp(26),dp(50));
        root.addView(box); setContentView(root);
        label("SENSOR   /   ESP32",14,aqua,true,0);
        status=label("Buscando sensor…",18,muted,true,16);
        count=label("—",94,ink,true,18);
        count.setSingleLine();
        label("PASADAS",15,muted,true,0);
        signal=label("Sin lectura",19,ink,true,24);
        label("Conecta el teléfono a la red Sensor-ESP32.\nClave   Prueba4826\nMantén la conexión sin internet.",15,muted,false,32);
        button("Abrir Wi-Fi",ink,Color.WHITE).setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        reset=button("Poner a cero",0xffd9eeeb,aqua);
        reset.setOnClickListener(v -> {
            reset.setEnabled(false);
            int token=generation;
            worker.execute(() -> query(true,token));
        });
    }
    protected void onResume(){
        super.onResume();
        int token=++generation;
        reset.setEnabled(false);
        worker=Executors.newSingleThreadScheduledExecutor();
        worker.scheduleWithFixedDelay(() -> query(false,token),0,350,TimeUnit.MILLISECONDS);
    }
    protected void onPause(){
        generation++; worker.shutdownNow(); super.onPause();
    }
    Network wifi() throws IOException {
        ConnectivityManager cm=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
        for(Network n:cm.getAllNetworks()){
            NetworkCapabilities c=cm.getNetworkCapabilities(n);
            if(c!=null && c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))return n;
        }
        throw new IOException();
    }
    void query(boolean clear,int token){
        HttpURLConnection h=null;
        try{
            URL u=new URL("http://192.168.4.1/"+(clear?"cero":"estado"));
            h=(HttpURLConnection)wifi().openConnection(u);
            h.setConnectTimeout(1100); h.setReadTimeout(1100);
            h.setInstanceFollowRedirects(false); h.setUseCaches(false);
            if(clear){
                h.setRequestMethod("POST"); h.setDoOutput(true);
                h.setFixedLengthStreamingMode(0); h.getOutputStream().close();
            }
            if(h.getResponseCode()!=200)throw new IOException();
            try(BufferedReader r=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"))){
                String line=r.readLine();
                if(line==null || !line.matches("P1,[0-9]{1,10},[01]"))throw new IOException();
                String[] f=line.split(",");
                runOnUiThread(() -> {
                    if(token!=generation)return;
                    status.setText("Conectado"); status.setTextColor(aqua);
                    count.setTextSize(Math.min(94,390/(f[1].length()+1)));
                    count.setText(f[1]);
                    signal.setText(f[2].equals("1")?"Objeto detectado":"Sensor libre");
                    reset.setEnabled(true); reset.setAlpha(1);
                });
            }
        }catch(Exception e){
            runOnUiThread(() -> {
                if(token!=generation)return;
                status.setText("Sin conexión"); status.setTextColor(0xffa14715);
                count.setText("—"); signal.setText("Esperando al ESP32…");
                reset.setEnabled(false); reset.setAlpha(0.5f);
                if(clear)Toast.makeText(this,"Reinicio sin confirmar",Toast.LENGTH_SHORT).show();
            });
        }finally{if(h!=null)h.disconnect();}
    }
}
