package com.shazo.tendamanager;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import android.content.SharedPreferences;
import java.util.*;

public class MainActivity extends Activity {
  WebView web; TextView status, devices; SharedPreferences prefs;
  boolean recording=false; ArrayList<String> macro=new ArrayList<>();
  String router="http://192.168.0.1/"; int dark=Color.rgb(31,31,31), orange=Color.rgb(244,105,22);
  public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(dark);getWindow().setNavigationBarColor(dark);prefs=getSharedPreferences("tenda",0);build();}
  void build(){
    LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(dark);
    LinearLayout bar=new LinearLayout(this);bar.setPadding(12,8,12,8);bar.setBackgroundColor(orange);
    TextView brand=new TextView(this);brand.setText("TENDA F3  •  MANAGER");brand.setTextColor(-1);brand.setTextSize(18);brand.setTypeface(null,1);bar.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
    Button settings=btn("Settings");settings.setOnClickListener(v->settings());bar.addView(settings);root.addView(bar);
    LinearLayout actions=new LinearLayout(this);actions.setPadding(3,2,3,2);
    String[] names={"Refresh","Devices","Bandwidth","Admin","Macro"};
    for(String n:names){Button x=btn(n);x.setTextSize(10);x.setOnClickListener(v->{switch(n){case "Refresh":web.reload();break;case "Devices":extract();break;case "Bandwidth":openSection("Bandwidth Control");break;case "Admin":openSection("Administration");break;case "Macro":recordMacro();break;}});actions.addView(x,new LinearLayout.LayoutParams(0,-2,1));}
    root.addView(actions);
    status=new TextView(this);status.setTextColor(0xff8bdc30);status.setPadding(12,5,12,5);status.setText("Connecting to router…");root.addView(status);
    devices=new TextView(this);devices.setTextColor(Color.LTGRAY);devices.setPadding(12,3,12,6);devices.setText("Connected device details will appear here.");root.addView(devices);
    web=new WebView(this);web.setBackgroundColor(0xff252525);WebSettings ws=web.getSettings();ws.setJavaScriptEnabled(true);ws.setDomStorageEnabled(true);ws.setUseWideViewPort(true);ws.setLoadWithOverviewMode(true);ws.setSupportZoom(true);ws.setBuiltInZoomControls(true);ws.setDisplayZoomControls(false);
    ws.setUserAgentString("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
    web.addJavascriptInterface(new Object(){@JavascriptInterface public void step(String value){if(recording)macro.add(value);}}, "MacroBridge");
    web.setWebViewClient(new WebViewClient(){public void onPageFinished(WebView v,String url){status.setText("Router page: "+url);installMacroRecorder();attemptLogin();}});
    root.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);web.loadUrl(router);
  }
  Button btn(String s){Button b=new Button(this);b.setText(s);b.setTextColor(-1);b.setAllCaps(false);return b;}
  void installMacroRecorder(){web.evaluateJavascript("(function(){if(window.__tendaMacroInstalled)return;window.__tendaMacroInstalled=true;function sel(e){if(e.id)return '#'+CSS.escape(e.id);if(e.name)return e.tagName.toLowerCase()+'[name='+JSON.stringify(e.name)+']';return e.tagName.toLowerCase()}document.addEventListener('click',e=>{if(window.__tendaRecord)MacroBridge.step('C|'+sel(e.target));},true);document.addEventListener('change',e=>{if(window.__tendaRecord && (e.target.matches('input,textarea,select')))MacroBridge.step('V|'+sel(e.target)+'|'+encodeURIComponent(e.target.value));},true);})();",null);}
  void attemptLogin(){
    String p=prefs.getString("password","Srabon");
    String js="(function(){var f=[...document.querySelectorAll('input')].find(x=>x.type==='password')||[...document.querySelectorAll('input')].find(x=>/password/i.test(x.name+' '+x.id));if(!f)return 'NO_PASSWORD_FIELD';f.focus();f.value="+org.json.JSONObject.quote(p)+";f.dispatchEvent(new Event('input',{bubbles:true}));f.dispatchEvent(new Event('change',{bubbles:true}));var b=[...document.querySelectorAll('button,input[type=submit],a')].find(x=>/login|登录/i.test((x.innerText||x.value||'')));if(b)b.click();else if(f.form)f.form.submit();return 'SUBMITTED';})()";
    web.evaluateJavascript(js,r->{if(r!=null&&r.contains("NO_PASSWORD_FIELD")){status.setText("Automatic login unavailable. Trying saved macro…");runMacro();}else status.setText("Submitting automatic login…");});
    new Handler().postDelayed(this::extract,2500);
  }
  void extract(){if(web==null)return;web.evaluateJavascript("(function(){return [...document.querySelectorAll('table')].map(t=>t.innerText).join('\\n\\n')||document.body.innerText.slice(0,6000)})()",r->{try{String s=new org.json.JSONTokener(r).nextValue().toString();devices.setText("ROUTER / CONNECTED DEVICES\n"+s);}catch(Exception e){devices.setText("Router loaded. Use Status or Online Devices in the router page.");}});}
  void openSection(String label){web.evaluateJavascript("(function(){let a=[...document.querySelectorAll('a,button,li,span')].find(x=>(x.innerText||'').trim().toLowerCase().includes("+org.json.JSONObject.quote(label.toLowerCase())+"));if(a)a.click();return !!a})()",r->status.setText("Opening "+label+"…"));}
  void settings(){
    LinearLayout box=new LinearLayout(this);box.setPadding(16,8,16,8);box.setOrientation(1);
    EditText pw=new EditText(this);pw.setHint("Router admin password");pw.setSingleLine();pw.setInputType(129);pw.setText(prefs.getString("password","Srabon"));box.addView(pw);
    TextView info=new TextView(this);info.setText("Saved locally on this phone. To change the router's actual admin password, open Administration in the router page and save it there.");info.setTextColor(0xff999999);box.addView(info);
    new AlertDialog.Builder(this).setTitle("Settings").setView(box).setPositiveButton("Save password",(d,w)->{prefs.edit().putString("password",pw.getText().toString()).apply();status.setText("App password saved.");}).setNeutralButton("Configure macro",(d,w)->recordMacro()).setNegativeButton("Close",null).show();
  }
  void recordMacro(){recording=!recording;web.evaluateJavascript("window.__tendaRecord="+recording+";",null);if(recording){macro.clear();status.setText("Recording page clicks and form changes. Complete the login manually, then tap Macro again to save.");}else{prefs.edit().putString("macro",android.text.TextUtils.join("\n",macro)).apply();status.setText("Saved "+macro.size()+" macro steps.");}}
  void runMacro(){String saved=prefs.getString("macro","");if(saved.isEmpty()){status.setText("Login failed; no macro saved. Configure it in Settings.");return;}StringBuilder js=new StringBuilder("(function(){");for(String line:saved.split("\n")){String[] a=line.split("\\|",3);if(a.length>=2){String selector=org.json.JSONObject.quote(a[1]);if(a[0].equals("C"))js.append("var e=document.querySelector(").append(selector).append(");if(e)e.click();");else if(a[0].equals("V")&&a.length==3){String val=org.json.JSONObject.quote(java.net.URLDecoder.decode(a[2]));js.append("var e=document.querySelector(").append(selector).append(");if(e){e.value=").append(val).append(";e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}));}");}}}js.append("})()");web.evaluateJavascript(js.toString(),null);}
  @Override public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
}
