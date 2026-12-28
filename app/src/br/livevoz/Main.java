package br.livevoz;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.InputStream;
import java.net.*;
import java.util.*;
import org.json.JSONObject;

public class Main extends Activity {
    private static final String REPO = "https://github.com/antonio88163/livevoz/";
    private static final int VERMELHO = 0xffe11d48, CINZA = 0xff666b78, BOTAO = 0xff33384d;
    private final String[] tipos = {"Comentários", "Presentes", "Seguidores", "Curtidas"};
    private final int[] n = new int[4];
    private final CheckBox[] ler = new CheckBox[4];
    private final Handler h = new Handler();

    private ImageView foto;
    private TextView selo, conta, estado, espera, resumo, log;
    private CheckBox nome;
    private SeekBar vel;
    private WebView web;
    private TextToSpeech voz;
    private LinearLayout raiz;
    private String js = "", nick = "", fotoUrl = "";
    private volatile int fila;
    private boolean aoVivo, visto, pediuLogin;
    private long inicio, recarga;
    private int vezes;

    private final Runnable busca = new Runnable() {
        public void run() {
            web.evaluateJavascript(js + "('" + nick + "')", null);
            h.postDelayed(this, 800);
        }
    };

    @Override public void onCreate(Bundle s) {
        super.onCreate(s);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        try (InputStream in = getAssets().open("js.js")) {
            js = new Scanner(in, "UTF-8").useDelimiter("\\A").next().trim();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        voz = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            public void onInit(int st) { voz.setLanguage(new Locale("pt", "BR")); }
        });
        voz.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            public void onStart(String id) {}
            public void onDone(String id) { acabou(id); }
            public void onError(String id) { acabou(id); }
        });
        montar();
        procurarAtualizacao();
    }

    private void acabou(String id) {
        if (id.startsWith("m") && fila > 0) fila--;
    }

    private TextView texto(String t, float tam) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(tam);
        v.setTextColor(Color.WHITE);
        return v;
    }

    private Button bt(LinearLayout onde, String t, int cor, View.OnClickListener c) {
        Button b = new Button(this);
        b.setText(t);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        GradientDrawable g = new GradientDrawable();
        g.setColor(cor);
        g.setCornerRadius(40);
        b.setBackground(g);
        b.setOnClickListener(c);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = 18;
        onde.addView(b, p);
        return b;
    }

    private GradientDrawable anel(int cor) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0xff333845);
        g.setStroke(8, cor);
        return g;
    }

    private void montar() {
        raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setPadding(32, 48, 32, 32);
        raiz.setBackgroundColor(0xff12141f);

        LinearLayout topo = new LinearLayout(this);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout moldura = new FrameLayout(this);
        foto = new ImageView(this);
        foto.setBackground(anel(CINZA));
        foto.setPadding(10, 10, 10, 10);
        moldura.addView(foto, 200, 200);
        selo = texto(" LIVE ", 11);
        selo.setBackgroundColor(VERMELHO);
        selo.setVisibility(View.GONE);
        moldura.addView(selo, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        topo.addView(moldura, 200, 200);
        LinearLayout dados = new LinearLayout(this);
        dados.setOrientation(LinearLayout.VERTICAL);
        dados.setPadding(30, 0, 0, 0);
        conta = texto("LiveVoz", 20);
        dados.addView(conta);
        estado = texto("● Desconectado", 14);
        dados.addView(estado);
        topo.addView(dados);
        raiz.addView(topo);

        final EditText usuario = new EditText(this);
        usuario.setHint("@teu_usuario");
        usuario.setSingleLine(true);
        usuario.setTextColor(Color.WHITE);
        usuario.setHintTextColor(CINZA);
        usuario.setText(getSharedPreferences("c", 0).getString("u", ""));
        raiz.addView(usuario);

        final LinearLayout op = new LinearLayout(this);
        op.setOrientation(LinearLayout.VERTICAL);
        op.setVisibility(View.GONE);

        bt(raiz, "Conectar na minha live", VERMELHO, new View.OnClickListener() {
            public void onClick(View v) {
                String u = usuario.getText().toString().trim().replace("@", "").toLowerCase(Locale.ROOT);
                if (!u.matches("[a-z0-9_.]+")) {
                    usuario.setError("Coloca o usuário, sem espaço");
                    return;
                }
                if (!u.equals(nick)) {
                    foto.setImageDrawable(null);
                    fotoUrl = "";
                }
                nick = u;
                getSharedPreferences("c", 0).edit().putString("u", nick).apply();
                abrir();
            }
        });
        bt(raiz, "Abrir o TikTok pra começar a live", BOTAO, new View.OnClickListener() {
            public void onClick(View v) {
                for (String p : new String[]{"com.zhiliaoapp.musically", "com.ss.android.ugc.trill"}) {
                    Intent i = getPackageManager().getLaunchIntentForPackage(p);
                    if (i != null) {
                        startActivity(i);
                        return;
                    }
                }
                Toast.makeText(Main.this, "Não achei o app do TikTok", Toast.LENGTH_LONG).show();
            }
        });

        FrameLayout tela = new FrameLayout(this);
        web = new WebView(this) {
            // a página continua achando que está visível quando o app é minimizado
            @Override protected void onWindowVisibilityChanged(int v) {
                super.onWindowVisibilityChanged(View.VISIBLE);
            }
        };
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setUserAgentString("Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0 Safari/537.36");
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);
        ws.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Ponte(), "LV");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return !url.startsWith("https://");
            }
        });
        web.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
                return false;
            }
        });
        android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setVisibility(View.INVISIBLE);
        tela.addView(web);
        espera = texto("A tua live aparece aqui quando tu abrir", 14);
        espera.setGravity(Gravity.CENTER);
        espera.setBackgroundColor(0xff1f2440);
        tela.addView(espera);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,
                (int) (getResources().getDisplayMetrics().heightPixels * 0.45f));
        p.topMargin = 24;
        raiz.addView(tela, p);

        resumo = texto("", 14);
        resumo.setPadding(0, 20, 0, 20);
        raiz.addView(resumo);
        contar();
        log = texto("", 16);
        log.setBackgroundColor(0xff1f2440);
        log.setPadding(24, 24, 24, 24);
        log.setMinLines(6);
        log.setMaxLines(20);
        raiz.addView(log, -1, -2);

        bt(raiz, "Calar / limpar fila", BOTAO, new View.OnClickListener() {
            public void onClick(View v) {
                voz.stop();
                fila = 0;
            }
        });
        bt(raiz, "⚙ Opções e login", BOTAO, new View.OnClickListener() {
            public void onClick(View v) {
                op.setVisibility(op.getVisibility() == View.GONE ? View.VISIBLE : View.GONE);
            }
        });

        for (int i = 0; i < 4; i++) {
            ler[i] = caixa(op, "Ler " + tipos[i].toLowerCase(), i < 2);
        }
        nome = caixa(op, "Dizer o nome", true);
        op.addView(texto("Velocidade da voz", 14));
        vel = new SeekBar(this);
        vel.setMax(100);
        vel.setProgress(40);
        op.addView(vel);
        bt(op, "Testar voz", BOTAO, new View.OnClickListener() {
            public void onClick(View v) {
                ajustarVelocidade();
                falar("Essa é a voz que vai ler o teu chat.");
            }
        });
        login(op, "Entrar com QR Code", "qrcode");
        login(op, "Entrar com telefone", "phone-or-email/phone-password");
        login(op, "Entrar com e-mail ou usuário", "phone-or-email/email");
        raiz.addView(op);

        ScrollView rolagem = new ScrollView(this);
        rolagem.setBackgroundColor(0xff12141f);
        rolagem.addView(raiz);
        setContentView(rolagem);
    }

    private CheckBox caixa(LinearLayout onde, String t, boolean marcada) {
        CheckBox c = new CheckBox(this);
        c.setText(t);
        c.setTextColor(Color.WHITE);
        c.setChecked(marcada);
        onde.addView(c);
        return c;
    }

    private void login(LinearLayout onde, String t, final String caminho) {
        bt(onde, t, BOTAO, new View.OnClickListener() {
            public void onClick(View v) {
                h.removeCallbacks(busca);
                espera.setVisibility(View.GONE);
                web.setVisibility(View.VISIBLE);
                web.loadUrl("https://www.tiktok.com/login/" + caminho);
                web.requestFocus();
                estado.setText("● Entra ali e depois toca em Conectar");
            }
        });
    }

    private String endereco() {
        return "https://www.tiktok.com/@" + Uri.encode(nick) + "/live";
    }

    private void abrir() {
        startService(new Intent(this, Fundo.class));
        conta.setText("@" + nick);
        estado.setText("● Procurando a tua live...");
        estado.setTextColor(Color.WHITE);
        visto = aoVivo = false;
        vezes = 0;
        recarga = inicio = System.currentTimeMillis();
        selo.setVisibility(View.GONE);
        foto.setBackground(anel(CINZA));
        web.setVisibility(View.INVISIBLE);
        espera.setVisibility(View.VISIBLE);
        web.loadUrl(endereco());
        h.removeCallbacks(busca);
        h.postDelayed(busca, 3000);
    }

    private void mudou(boolean on, boolean fim, String f, boolean login, boolean meu) {
        if (f.startsWith("https://") && !f.equals(fotoUrl)) baixar(f);
        web.setVisibility(meu || login ? View.VISIBLE : View.INVISIBLE);
        espera.setVisibility(meu || login ? View.GONE : View.VISIBLE);
        if (login) {
            if (!pediuLogin) {
                pediuLogin = true;
                estado.setText("● Entra na tua conta ali embaixo");
                falar("Entra na tua conta do TikTok.");
            }
            return;
        }
        if (pediuLogin) {
            pediuLogin = false;
            abrir();
            return;
        }
        if (!meu && !fim && System.currentTimeMillis() - recarga > 30000) {
            recarga = System.currentTimeMillis();
            web.loadUrl(endereco());
        }
        if (on != visto) {
            visto = on;
            vezes = 0;
        }
        if (++vezes < 3 || on == aoVivo) return;
        if (!on && !fim && System.currentTimeMillis() - inicio < 12000) return;
        aoVivo = on;
        selo.setVisibility(on ? View.VISIBLE : View.GONE);
        foto.setBackground(anel(on ? VERMELHO : CINZA));
        estado.setText(on ? "● AO VIVO, conectado" : "● Offline. Abre a tua live.");
        estado.setTextColor(on ? 0xff4ade80 : 0xfff87171);
        falar(on ? "Conectado à tua live." : "Não está conectado à live. Abre a tua live.");
    }

    private void chegou(String quem, String frase, int tipo) {
        if (tipo < 0 || tipo > 3) return;
        n[tipo]++;
        contar();
        String velho = log.getText().toString();
        log.setText(quem + ": " + frase + "\n" + velho.substring(0, Math.min(velho.length(), 1500)));
        // presente sempre é agradecido, mesmo com a fila cheia
        if (!ler[tipo].isChecked() || (tipo != 1 && fila >= 3)) return;
        String fala = frase;
        if (tipo == 1) fala = quem + " " + frase;
        else if (nome.isChecked()) fala = quem + (tipo == 0 ? " disse: " : " ") + frase;
        ajustarVelocidade();
        fila++;
        voz.speak(fala, TextToSpeech.QUEUE_ADD, null, "m" + System.nanoTime());
    }

    private void contar() {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            s.append(tipos[i]).append(": ").append(n[i]).append(i == 1 ? "\n" : "   ");
        }
        resumo.setText(s);
    }

    private void ajustarVelocidade() {
        voz.setSpeechRate(0.6f + vel.getProgress() / 100f);
    }

    private void falar(String t) {
        voz.speak(t, TextToSpeech.QUEUE_ADD, null, "s" + System.nanoTime());
    }

    private void baixar(final String f) {
        fotoUrl = f;
        new Thread() {
            public void run() {
                try (InputStream in = new URL(f).openStream()) {
                    final Bitmap b = BitmapFactory.decodeStream(in);
                    if (b != null) runOnUiThread(new Runnable() {
                        public void run() { foto.setImageBitmap(redonda(b)); }
                    });
                } catch (Exception ignorado) {
                    // sem foto, o app segue normal
                }
            }
        }.start();
    }

    private Bitmap redonda(Bitmap b) {
        Bitmap q = Bitmap.createScaledBitmap(b, 200, 200, true);
        Bitmap r = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new BitmapShader(q, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        new Canvas(r).drawCircle(100, 100, 100, p);
        return r;
    }

    /** Lê o version.json da última versão publicada e oferece o download. */
    private void procurarAtualizacao() {
        new Thread() {
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection)
                            new URL(REPO + "releases/latest/download/version.json").openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(8000);
                    c.setUseCaches(false);
                    final JSONObject v;
                    try (InputStream in = c.getInputStream()) {
                        v = new JSONObject(new Scanner(in, "UTF-8").useDelimiter("\\A").next());
                    }
                    final String url = v.getString("url");
                    int atual = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
                    if (v.getInt("versionCode") <= atual || !url.startsWith(REPO)) return;
                    runOnUiThread(new Runnable() {
                        public void run() { avisar(url); }
                    });
                } catch (Exception ignorado) {
                    // sem internet ou sem versão publicada
                }
            }
        }.start();
    }

    private void avisar(final String url) {
        if (isFinishing()) return;
        final View.OnClickListener baixarNova = new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            }
        };
        bt(raiz, "⬇ Atualizar o LiveVoz", 0xff16a34a, baixarNova);
        new AlertDialog.Builder(this)
                .setTitle("Tem versão nova")
                .setMessage("Baixa e toca em Instalar pra atualizar.")
                .setPositiveButton("Baixar", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { baixarNova.onClick(null); }
                })
                .setNegativeButton("Depois", null)
                .show();
    }

    public class Ponte {
        @JavascriptInterface public void status(final boolean on, final boolean fim, final String f,
                                                final boolean login, final boolean meu) {
            runOnUiThread(new Runnable() {
                public void run() { mudou(on, fim, f, login, meu); }
            });
        }

        @JavascriptInterface public void msg(final String quem, final String frase, final int tipo) {
            runOnUiThread(new Runnable() {
                public void run() { chegou(quem, frase, tipo); }
            });
        }
    }

    @Override public void onBackPressed() { moveTaskToBack(true); }

    @Override public void onDestroy() {
        stopService(new Intent(this, Fundo.class));
        h.removeCallbacks(busca);
        web.destroy();
        voz.shutdown();
        super.onDestroy();
    }
}
