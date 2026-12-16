package dev.tarantsov.moya;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.speech.RecognizerIntent;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class MainActivity extends Activity {
    static final int BG=0xfff5f4fa, INK=0xff211e38, MUTED=0xff68657c, VIOLET=0xff533dc9,
        LIME=0xffd6fa96, WHITE=Color.WHITE;
    static class Task {
        String title;
        boolean done;
        Task(String t,boolean d){title=t;done=d;}
    }
    final ArrayList<Task> tasks=new ArrayList<>();
    LinearLayout list,track;
    TextView count,headline;
    EditText input;
    ScrollView scroll;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int radius){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color);g.setCornerRadius(dp(radius));return g;
    }
    LinearLayout box(boolean vertical){
        LinearLayout b=new LinearLayout(this);
        b.setOrientation(vertical?1:0);b.setGravity(Gravity.CENTER_VERTICAL);return b;
    }
    TextView label(String s,int size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);
        if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }
    void gap(LinearLayout p,int n){p.addView(new Space(this),dp(n),dp(n));}
    void stretch(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    TextView button(String text,String description,int bg,int fg, Runnable action){
        TextView v=label(text,25,fg,false);v.setGravity(Gravity.CENTER);
        v.setContentDescription(description);v.setBackground(shape(bg,18));
        v.setOnClickListener(x->action.run());return v;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        try{
            JSONArray data=new JSONArray(getPreferences(0).getString("items","[]"));
            for(int i=0;i<data.length();i++){
                JSONArray row=data.getJSONArray(i);
                tasks.add(new Task(row.getString(0),row.getBoolean(1)));
            }
        }catch(JSONException e){toast("Не удалось прочитать список");}
        LinearLayout root=box(true);
        root.setBackgroundColor(BG);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(8208);
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v,w)->{
                Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime()|WindowInsets.Type.displayCutout());
                v.setPadding(i.left+dp(18),i.top+dp(12),i.right+dp(18),i.bottom+dp(12));return w;
            });
        }else root.setPadding(dp(18),dp(12),dp(18),dp(12));
        scroll=new ScrollView(this);
        LinearLayout page=box(true);
        scroll.addView(page);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        gap(page,10);
        String date=new SimpleDateFormat("EEEE, d MMMM",new Locale("ru")).format(new Date());
        page.addView(label(date.toUpperCase(new Locale("ru")),12,VIOLET,true));
        gap(page,4);page.addView(label("Мои дела",35,INK,true));gap(page,20);
        LinearLayout card=box(true),top=box(false);
        card.setBackground(shape(VIOLET,26));card.setPadding(dp(20),dp(21),dp(20),dp(22));
        headline=label("",20,WHITE,true);count=label("",16,LIME,true);
        stretch(top,headline);top.addView(count);card.addView(top);gap(card,20);
        track=box(false);track.setBackground(shape(0xff806ee1,6));
        card.addView(track,-1,dp(9));page.addView(card);gap(page,12);
        list=box(true);page.addView(list);
        gap(root,10);
        LinearLayout bar=box(false);bar.setBackground(shape(WHITE,24));
        bar.setPadding(dp(6),dp(6),dp(6),dp(6));
        View mic=new View(this){
            protected void onDraw(Canvas c){
                c.scale(getWidth()/48f,getHeight()/48f);
                Paint p=new Paint(1);p.setColor(VIOLET);
                c.drawRoundRect(20,11,28,26,4,4,p);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.4f);p.setStrokeCap(Paint.Cap.ROUND);
                c.drawArc(15,13,33,31,0,180,false,p);c.drawLine(24,31,24,36,p);
            }
        };
        mic.setBackground(shape(0xffefebff,18));mic.setContentDescription("Продиктовать задачу");
        mic.setOnClickListener(v->voice());bar.addView(mic,dp(48),dp(48));
        input=new EditText(this);input.setHint("Новое дело");input.setTextColor(INK);
        input.setHintTextColor(MUTED);input.setBackground(null);input.setSingleLine();
        input.setPadding(dp(12),0,dp(6),0);input.setTextSize(17);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setOnEditorActionListener((v,a,e)->{if(a==6){add();return true;}return false;});
        if(state!=null)input.setText(state.getString("draft",""));
        stretch(bar,input);
        bar.addView(button("＋","Добавить",VIOLET,WHITE,this::add),dp(48),dp(48));
        root.addView(bar);setContentView(root);render();
    }
    protected void onSaveInstanceState(Bundle b){
        b.putString("draft",input.getText().toString());super.onSaveInstanceState(b);
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    void add(){
        String s=input.getText().toString().trim();
        if(s.isEmpty()){toast("Введите или продиктуйте дело");return;}
        tasks.add(0,new Task(s,false));input.setText("");save();scroll.scrollTo(0,0);
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(),0);
    }
    void save(){
        JSONArray data=new JSONArray();
        for(Task t:tasks)data.put(new JSONArray().put(t.title).put(t.done));
        getPreferences(0).edit().putString("items",data.toString()).apply();render();
    }
    void render(){
        list.removeAllViews();track.removeAllViews();
        int done=0,n=tasks.size();
        for(Task t:tasks)if(t.done)done++;
        headline.setText(n==0?"Начнём с малого":done==n?"Всё сделано!":"Выполнено");
        count.setText(done+" / "+n);
        track.setWeightSum(Math.max(n,1));
        View fill=new View(this);fill.setBackground(shape(LIME,6));
        track.addView(fill,new LinearLayout.LayoutParams(0,-1,done));
        if(n==0){
            gap(list,44);
            TextView tip=label("Пока дел нет\nВведите задачу или нажмите\nна микрофон внизу",17,MUTED,false);
            tip.setGravity(Gravity.CENTER);tip.setLineSpacing(dp(4),1);list.addView(tip,-1,-2);
        }
        for(boolean complete:new boolean[]{false,true}){
            if((complete?done:n-done)==0)continue;
            gap(list,14);list.addView(label(complete?"Готово":"В планах",18,INK,true));
            for(Task t:tasks)if(t.done==complete){
                gap(list,10);
                LinearLayout row=box(false);row.setBackground(shape(WHITE,20));
                row.setPadding(dp(4),dp(8),dp(4),dp(8));
                TextView check=button(t.done?"✓":"○",t.done?"Вернуть в планы":"Выполнить",0,VIOLET,()->{t.done=!t.done;save();});
                row.addView(check,dp(48),dp(48));
                TextView title=label(t.title,17,t.done?MUTED:INK,false);
                if(t.done)title.setPaintFlags(title.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);
                title.setOnClickListener(v->check.performClick());stretch(row,title);
                row.addView(button("×","Удалить",0,MUTED,()->new AlertDialog.Builder(this)
                    .setTitle("Удалить дело?").setMessage(t.title).setNegativeButton("Отмена",null)
                    .setPositiveButton("Удалить",(d,i)->{tasks.remove(t);save();}).show()),dp(48),dp(48));
                list.addView(row);
            }
        }
    }
    void voice(){
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ru-RU")
            .putExtra(RecognizerIntent.EXTRA_PROMPT,"Какое дело добавить?");
        try{startActivityForResult(i,7);}
        catch(ActivityNotFoundException|SecurityException e){toast("Голосовой ввод недоступен. Введите дело вручную.");}
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=7||result!=RESULT_OK||data==null)return;
        ArrayList<String> words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if(words==null||words.isEmpty()){toast("Попробуйте ещё раз");return;}
        if(input.length()>0)input.append(" ");
        input.append(words.get(0));input.setSelection(input.length());
    }
}
