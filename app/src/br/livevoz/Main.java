package br.livevoz;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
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
    private static final int VERMELHO = 0xffff2e74, CINZA = 0xff55524a, OURO = 0xffe9ba46, ESCURO = 0xff1a1304, BOTAO = 0xff232226,
            CARTAO = 0xff141417, BORDA = 0xff3b321d, APAGADO = 0xffa9a498;
    private final TextView[] numeros = new TextView[4];
    private ScrollView rolagem, ajustesTela;
    private FrameLayout janela;
    private SharedPreferences prefs;
    private TextView contaTikTok, contaApp;
    private long ultimaBusca;
    private String linkNovo;
    private final String[] tipos = {"Comentários", "Presentes", "Seguidores", "Curtidas"};
    private final int[] n = new int[4];
    private final Switch[] ler = new Switch[4];
    private final Handler h = new Handler();

    private ImageView foto;
    private TextView selo, conta, estado, espera, log;
    private Switch nome;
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
        prefs = getSharedPreferences("c", 0);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        try (InputStream in = getAssets().open("js.js")) {
            js = new Scanner(in, "UTF-8").useDelimiter("\\A").next().trim();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        voz = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            public void onInit(int st) {
                if (st == TextToSpeech.SUCCESS && voz != null) voz.setLanguage(new Locale("pt", "BR"));
            }
        });
        voz.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            public void onStart(String id) {}
            public void onDone(String id) { acabou(id); }
            public void onError(String id) { acabou(id); }
        });
        montar();
    }

    // confere se tem versão nova sempre que o app volta pra tela (no máximo a cada 10 min)
    @Override public void onResume() {
        super.onResume();
        if (linkNovo == null && System.currentTimeMillis() - ultimaBusca > 600000) {
            ultimaBusca = System.currentTimeMillis();
            procurarAtualizacao();
        }
    }

    private void acabou(String id) {
        if (id.startsWith("m") && fila > 0) fila--;
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView texto(String t, float tam) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(tam);
        v.setTextColor(Color.WHITE);
        return v;
    }

    private TextView titulo(LinearLayout onde, String t) {
        TextView v = texto(t, 12);
        v.setTextColor(OURO);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setLetterSpacing(0.12f);
        v.setPadding(0, 0, 0, dp(8));
        onde.addView(v);
        return v;
    }

    private GradientDrawable caixaRedonda(int cor, float raio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(cor);
        g.setCornerRadius(dp(raio));
        return g;
    }

    private GradientDrawable degrade(float raio, int... cores) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, cores);
        g.setCornerRadius(dp(raio));
        return g;
    }

    private LinearLayout cartao(LinearLayout onde) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = caixaRedonda(CARTAO, 20);
        g.setStroke(dp(1), BORDA);
        c.setBackground(g);
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(14);
        onde.addView(c, p);
        return c;
    }

    private Button bt(LinearLayout onde, String t, GradientDrawable fundo, View.OnClickListener c) {
        Button b = new Button(this);
        b.setText(t);
        b.setTextSize(15);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setStateListAnimator(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff), fundo, null));
        b.setOnClickListener(c);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(52));
        p.topMargin = dp(10);
        onde.addView(b, p);
        return b;
    }

    private GradientDrawable anel(int cor) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(CARTAO);
        g.setStroke(dp(3), cor);
        return g;
    }

    private void situacao(String t, int cor) {
        estado.setText(t);
        estado.setTextColor(cor);
        estado.setBackground(caixaRedonda((cor & 0x00ffffff) | 0x22000000, 20));
    }

    private void montar() {
        raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setPadding(dp(16), dp(16), dp(16), dp(28));

        LinearLayout topo = new LinearLayout(this);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        topo.setPadding(dp(16), dp(18), dp(16), dp(18));
        GradientDrawable capa = degrade(24, 0xff2b2210, 0xff17151a, 0xff0f0e11);
        capa.setStroke(dp(1), 0x99e9ba46);
        topo.setBackground(capa);
        FrameLayout moldura = new FrameLayout(this);
        foto = new ImageView(this);
        foto.setBackground(anel(OURO));
        foto.setPadding(dp(5), dp(5), dp(5), dp(5));
        fotoPadrao();
        moldura.addView(foto, dp(72), dp(72));
        selo = texto(" AO VIVO ", 10);
        selo.setTypeface(Typeface.DEFAULT_BOLD);
        selo.setBackground(caixaRedonda(VERMELHO, 8));
        selo.setVisibility(View.GONE);
        moldura.addView(selo, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        topo.addView(moldura, dp(72), dp(72));
        LinearLayout dados = new LinearLayout(this);
        dados.setOrientation(LinearLayout.VERTICAL);
        dados.setPadding(dp(14), 0, 0, 0);
        TextView marca = texto("Antônio Live", 23);
        marca.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        marca.setTextColor(0xfff4d27a);
        dados.addView(marca);
        conta = texto("Teu chat em voz alta", 13);
        conta.setTextColor(APAGADO);
        dados.addView(conta);
        estado = texto("", 12);
        estado.setPadding(dp(10), dp(4), dp(10), dp(4));
        LinearLayout.LayoutParams pe = new LinearLayout.LayoutParams(-2, -2);
        pe.topMargin = dp(8);
        dados.addView(estado, pe);
        situacao("● Desconectado", 0xffa9a498);
        topo.addView(dados, new LinearLayout.LayoutParams(0, -2, 1));
        TextView engrenagem = texto("⚙", 24);
        engrenagem.setGravity(Gravity.CENTER);
        engrenagem.setContentDescription("Configurações");
        engrenagem.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff), caixaRedonda(0x22ffffff, 22), null));
        engrenagem.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                atualizarContas();
                ajustesTela.scrollTo(0, 0);
                ajustesTela.setVisibility(View.VISIBLE);
            }
        });
        LinearLayout.LayoutParams pg = new LinearLayout.LayoutParams(dp(44), dp(44));
        pg.gravity = Gravity.TOP;
        topo.addView(engrenagem, pg);
        raiz.addView(topo);

        LinearLayout entrar = cartao(raiz);
        titulo(entrar, "TEU @ DO TIKTOK");
        final EditText usuario = new EditText(this);
        usuario.setHint("@teu_usuario");
        usuario.setSingleLine(true);
        usuario.setTextSize(16);
        usuario.setTextColor(Color.WHITE);
        usuario.setHintTextColor(0xff6f6a60);
        usuario.setBackground(caixaRedonda(0xff0c0c0e, 14));
        usuario.setPadding(dp(14), dp(13), dp(14), dp(13));
        usuario.setText(getSharedPreferences("c", 0).getString("u", ""));
        entrar.addView(usuario, -1, -2);

        Button conectar = bt(entrar, "▶  Conectar na minha live", degrade(16, 0xffffe7a3, 0xffe9ba46, 0xffc8922a), new View.OnClickListener() {
            public void onClick(View v) {
                String u = usuario.getText().toString().trim().replace("@", "").toLowerCase(Locale.ROOT);
                if (!u.matches("[a-z0-9_.]+")) {
                    usuario.setError("Coloca o usuário, sem espaço");
                    return;
                }
                if (!u.equals(nick)) {
                    fotoPadrao();
                    fotoUrl = "";
                }
                nick = u;
                ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                        .hideSoftInputFromWindow(v.getWindowToken(), 0);
                usuario.clearFocus();
                getSharedPreferences("c", 0).edit().putString("u", nick).apply();
                abrir();
            }
        });
        conectar.setTextColor(ESCURO);
        bt(entrar, "Abrir o TikTok pra começar a live", caixaRedonda(BOTAO, 16), new View.OnClickListener() {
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
        espera = texto("A tua live aparece aqui\nquando tu conectar", 14);
        espera.setTextColor(APAGADO);
        espera.setGravity(Gravity.CENTER);
        Drawable marcaEspera = getDrawable(R.mipmap.ic);
        marcaEspera.setBounds(0, 0, dp(72), dp(72));
        espera.setCompoundDrawables(null, marcaEspera, null, null);
        espera.setCompoundDrawablePadding(dp(14));
        espera.setPadding(0, dp(90), 0, 0);
        espera.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable ge = caixaRedonda(CARTAO, 20);
        ge.setStroke(dp(1), BORDA);
        espera.setBackground(ge);
        tela.addView(espera);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,
                (int) (getResources().getDisplayMetrics().heightPixels * 0.45f));
        p.topMargin = dp(14);
        raiz.addView(tela, p);

                for (int linha = 0; linha < 2; linha++) {
            LinearLayout l = new LinearLayout(this);
            for (int col = 0; col < 2; col++) {
                int i = linha * 2 + col;
                LinearLayout q = new LinearLayout(this);
                q.setOrientation(LinearLayout.VERTICAL);
                GradientDrawable gq = caixaRedonda(CARTAO, 18);
                gq.setStroke(dp(1), BORDA);
                q.setBackground(gq);
                q.setPadding(dp(16), dp(12), dp(16), dp(12));
                numeros[i] = texto("0", 26);
                numeros[i].setTextColor(0xfff4d27a);
                numeros[i].setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
                q.addView(numeros[i]);
                TextView nomeTipo = texto(tipos[i], 12);
                nomeTipo.setTextColor(APAGADO);
                q.addView(nomeTipo);
                LinearLayout.LayoutParams pq = new LinearLayout.LayoutParams(0, -2, 1);
                if (col == 1) pq.leftMargin = dp(10);
                l.addView(q, pq);
            }
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, -2);
            pl.topMargin = dp(linha == 0 ? 14 : 10);
            raiz.addView(l, pl);
        }

        LinearLayout chat = cartao(raiz);
        titulo(chat, "CHAT");
        log = texto("", 15);
        log.setHint("Os comentários aparecem aqui");
        log.setHintTextColor(0xff6f6a60);
        log.setLineSpacing(dp(4), 1);
        log.setMinLines(5);
        log.setMaxLines(14);
        chat.addView(log, -1, -2);
        bt(chat, "🔇  Calar / limpar fila", caixaRedonda(BOTAO, 16), new View.OnClickListener() {
            public void onClick(View v) {
                voz.stop();
                fila = 0;
            }
        });

        rolagem = new ScrollView(this);
        rolagem.setFillViewport(true);
        // no tablet ou no PC o conteúdo fica centralizado, sem esticar
        FrameLayout meio = new FrameLayout(this);
        int largura = getResources().getDisplayMetrics().widthPixels > dp(560) ? dp(520) : -1;
        meio.addView(raiz, new FrameLayout.LayoutParams(largura, -2, Gravity.CENTER_HORIZONTAL));
        rolagem.addView(meio);
        janela = new FrameLayout(this);
        janela.setBackgroundColor(0xff09090b);
        janela.addView(rolagem);
        montarAjustes();
        janela.addView(ajustesTela);
        if (Login.precisa(this)) janela.addView(new Login(this));
        janela.addView(new Abertura(this));
        setContentView(janela);
        String salva = prefs.getString("foto", "");
        if (salva.startsWith("https://")) baixar(salva);
    }

    private void montarAjustes() {
        LinearLayout op = new LinearLayout(this);
        op.setOrientation(LinearLayout.VERTICAL);
        op.setPadding(dp(16), dp(16), dp(16), dp(28));

        LinearLayout barra = new LinearLayout(this);
        barra.setGravity(Gravity.CENTER_VERTICAL);
        TextView voltar = texto("←", 24);
        voltar.setGravity(Gravity.CENTER);
        voltar.setContentDescription("Voltar");
        voltar.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff), caixaRedonda(CARTAO, 22), null));
        voltar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { ajustesTela.setVisibility(View.GONE); }
        });
        barra.addView(voltar, dp(44), dp(44));
        TextView t = texto("Configurações", 22);
        t.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        t.setPadding(dp(14), 0, 0, 0);
        barra.addView(t);
        op.addView(barra);

        LinearLayout acesso = cartao(op);
        titulo(acesso, "CONTA DO TIKTOK");
        contaTikTok = texto("", 15);
        acesso.addView(contaTikTok);
        login(acesso, "Entrar com QR Code", "qrcode");
        login(acesso, "Entrar com telefone", "phone-or-email/phone-password");
        login(acesso, "Entrar com e-mail ou usuário", "phone-or-email/email");
        bt(acesso, "Sair da conta do TikTok", caixaRedonda(0xff4a1d2f, 16), new View.OnClickListener() {
            public void onClick(View v) { sairDoTikTok(); }
        });

        LinearLayout leitura = cartao(op);
        titulo(leitura, "O QUE LER");
        for (int i = 0; i < 4; i++) {
            ler[i] = chave(leitura, "Ler " + tipos[i].toLowerCase(), "ler" + i, i < 2);
        }
        nome = chave(leitura, "Dizer o nome", "nome", true);

        LinearLayout ajustes = cartao(op);
        titulo(ajustes, "VOZ");
        ajustes.addView(texto("Velocidade", 14));
        vel = new SeekBar(this);
        vel.setMax(100);
        vel.setProgress(prefs.getInt("vel", 40));
        vel.setPadding(dp(12), dp(10), dp(12), dp(6));
        vel.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int v, boolean u) { prefs.edit().putInt("vel", v).apply(); }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
        ajustes.addView(vel);
        bt(ajustes, "🔊  Testar voz", caixaRedonda(BOTAO, 16), new View.OnClickListener() {
            public void onClick(View v) {
                ajustarVelocidade();
                falar("Essa é a voz que vai ler o teu chat.");
            }
        });

        if (getString(R.string.firebase_key).length() > 0) {
            LinearLayout app = cartao(op);
            titulo(app, "CONTA DO APP");
            contaApp = texto("", 15);
            app.addView(contaApp);
            bt(app, "Sair do app", caixaRedonda(0xff4a1d2f, 16), new View.OnClickListener() {
                public void onClick(View v) {
                    prefs.edit().remove("email").apply();
                    ajustesTela.setVisibility(View.GONE);
                    janela.addView(new Login(Main.this));
                }
            });
        }

        LinearLayout sobre = cartao(op);
        titulo(sobre, "SOBRE");
        String versao = "";
        try {
            versao = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignorado) {
            // o próprio pacote sempre existe
        }
        sobre.addView(texto("Antônio Live, versão " + versao, 14));

        ajustesTela = new ScrollView(this);
        ajustesTela.setBackgroundColor(0xff09090b);
        ajustesTela.setClickable(true);
        ajustesTela.setVisibility(View.GONE);
        FrameLayout meio = new FrameLayout(this);
        int largura = getResources().getDisplayMetrics().widthPixels > dp(560) ? dp(520) : -1;
        meio.addView(op, new FrameLayout.LayoutParams(largura, -2, Gravity.CENTER_HORIZONTAL));
        ajustesTela.addView(meio);
    }

    private void atualizarContas() {
        String u = prefs.getString("u", "");
        contaTikTok.setText(u.length() == 0 ? "Nenhum @ salvo ainda" : "@" + u);
        if (contaApp != null) contaApp.setText(prefs.getString("email", ""));
    }

    private void sairDoTikTok() {
        h.removeCallbacks(busca);
        stopService(new Intent(this, Fundo.class));
        android.webkit.CookieManager.getInstance().removeAllCookies(null);
        android.webkit.CookieManager.getInstance().flush();
        WebStorage.getInstance().deleteAllData();
        web.loadUrl("about:blank");
        web.setVisibility(View.INVISIBLE);
        espera.setVisibility(View.VISIBLE);
        selo.setVisibility(View.GONE);
        fotoUrl = "";
        prefs.edit().remove("foto").apply();
        fotoPadrao();
        aoVivo = visto = pediuLogin = false;
        situacao("● Desconectado", 0xffa9a498);
        ajustesTela.setVisibility(View.GONE);
        Toast.makeText(this, "Saiu da conta do TikTok", Toast.LENGTH_SHORT).show();
    }

    private void fotoPadrao() {
        foto.setImageBitmap(redonda(desenhar(getDrawable(R.mipmap.ic))));
    }

    private Bitmap desenhar(Drawable d) {
        Bitmap b = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, 200, 200);
        d.draw(new Canvas(b));
        return b;
    }

    private Switch chave(LinearLayout onde, String t, final String id, boolean padrao) {
        Switch c = new Switch(this);
        c.setText(t);
        c.setTextSize(15);
        c.setTextColor(Color.WHITE);
        c.setChecked(prefs.getBoolean(id, padrao));
        c.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean v) { prefs.edit().putBoolean(id, v).apply(); }
        });
        c.setPadding(0, dp(10), 0, dp(10));
        onde.addView(c, -1, -2);
        return c;
    }

    private void login(LinearLayout onde, String t, final String caminho) {
        bt(onde, t, caixaRedonda(BOTAO, 16), new View.OnClickListener() {
            public void onClick(View v) {
                ajustesTela.setVisibility(View.GONE);
                h.removeCallbacks(busca);
                espera.setVisibility(View.GONE);
                web.setVisibility(View.VISIBLE);
                rolagem.smoothScrollTo(0, ((View) web.getParent()).getTop());
                web.loadUrl("https://www.tiktok.com/login/" + caminho);
                web.requestFocus();
                situacao("● Entra ali e toca em Conectar", 0xffffc23d);
            }
        });
    }

    private String endereco() {
        return "https://www.tiktok.com/@" + Uri.encode(nick) + "/live";
    }

    private void abrir() {
        startService(new Intent(this, Fundo.class));
        conta.setText("@" + nick);
        situacao("● Procurando a tua live...", 0xffffc23d);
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
                situacao("● Entra na tua conta ali embaixo", 0xffffc23d);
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
        foto.setBackground(anel(on ? OURO : CINZA));
        situacao(on ? "● AO VIVO, conectado" : "● Offline. Abre a tua live.", on ? 0xff4ade80 : 0xfff87171);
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
        for (int i = 0; i < 4; i++) numeros[i].setText(String.valueOf(n[i]));
    }

    private void ajustarVelocidade() {
        voz.setSpeechRate(0.6f + vel.getProgress() / 100f);
    }

    private void falar(String t) {
        voz.speak(t, TextToSpeech.QUEUE_ADD, null, "s" + System.nanoTime());
    }

    private void baixar(final String f) {
        fotoUrl = f;
        prefs.edit().putString("foto", f).apply();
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
                        public void run() { linkNovo = url; avisar(url); }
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
        Button novo = bt(raiz, "⬇  Atualizar o app", degrade(16, 0xffffe7a3, 0xffc8922a), baixarNova);
        novo.setTextColor(ESCURO);
        raiz.removeView(novo);
        raiz.addView(novo, 1);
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

    @Override public void onBackPressed() {
        if (ajustesTela.getVisibility() == View.VISIBLE) ajustesTela.setVisibility(View.GONE);
        else moveTaskToBack(true);
    }

    @Override public void onDestroy() {
        stopService(new Intent(this, Fundo.class));
        h.removeCallbacks(busca);
        web.destroy();
        voz.shutdown();
        super.onDestroy();
    }
}
