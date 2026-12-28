package br.livevoz;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.Scanner;
import org.json.JSONObject;

/** Tela de entrada com e-mail e senha (Firebase Authentication, via REST). */
public class Login extends ScrollView {
    private final Activity a;
    private final String chave;
    private final SharedPreferences prefs;
    private final EditText email, senha;
    private final TextView aviso;
    private final Button entrar, criar, esqueci, confirmei, reenviar;
    private String token = "";

    static boolean precisa(Activity a) {
        return a.getString(R.string.firebase_key).length() > 0
                && a.getSharedPreferences("c", 0).getString("email", "").length() == 0;
    }

    Login(Activity atividade) {
        super(atividade);
        a = atividade;
        chave = a.getString(R.string.firebase_key);
        prefs = a.getSharedPreferences("c", 0);
        setBackgroundColor(0xff09090b);
        setFillViewport(true);
        setClickable(true);

        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setPadding(dp(28), dp(32), dp(28), dp(32));

        ImageView logo = new ImageView(a);
        logo.setImageResource(R.mipmap.ic);
        c.addView(logo, dp(96), dp(96));
        TextView t = texto("Antônio Live", 28);
        t.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        t.setPadding(0, dp(14), 0, dp(2));
        c.addView(t);
        TextView sub = texto("Entra pra usar o app", 14);
        sub.setTextColor(0xffa9a498);
        sub.setPadding(0, 0, 0, dp(16));
        c.addView(sub);

        email = campo(c, "E-mail", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        senha = campo(c, "Senha (6 ou mais)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        aviso = texto("", 14);
        aviso.setTextColor(0xffffc23d);
        aviso.setGravity(Gravity.CENTER);
        aviso.setPadding(0, dp(12), 0, 0);
        c.addView(aviso);

        entrar = botao(c, "Entrar", true, new Runnable() { public void run() { autenticar(false); } });
        criar = botao(c, "Criar conta", false, new Runnable() { public void run() { autenticar(true); } });
        confirmei = botao(c, "Já confirmei meu e-mail", true, new Runnable() { public void run() { conferir(); } });
        reenviar = botao(c, "Reenviar o e-mail", false, new Runnable() { public void run() { mandarConfirmacao(); } });
        esqueci = botao(c, "Esqueci a senha", false, new Runnable() { public void run() { recuperar(); } });
        confirmei.setVisibility(GONE);
        reenviar.setVisibility(GONE);
        addView(c);
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView texto(String s, float tam) {
        TextView v = new TextView(a);
        v.setText(s);
        v.setTextSize(tam);
        v.setTextColor(Color.WHITE);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    private EditText campo(LinearLayout onde, String dica, int tipo) {
        EditText e = new EditText(a);
        e.setHint(dica);
        e.setInputType(tipo);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(0xff6f6a60);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xff141417);
        g.setStroke(dp(1), 0xff3b321d);
        g.setCornerRadius(dp(14));
        e.setBackground(g);
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(10);
        onde.addView(e, p);
        return e;
    }

    private Button botao(LinearLayout onde, String s, boolean forte, final Runnable r) {
        Button b = new Button(a);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(forte ? 0xff1a1304 : Color.WHITE);
        b.setStateListAnimator(null);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                forte ? new int[]{0xffffe7a3, 0xffc8922a} : new int[]{0xff232226, 0xff232226});
        g.setCornerRadius(dp(16));
        b.setBackground(g);
        b.setOnClickListener(new OnClickListener() { public void onClick(View v) { r.run(); } });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(52));
        p.topMargin = dp(10);
        onde.addView(b, p);
        return b;
    }

    private interface Depois { void ok(JSONObject r) throws Exception; }

    private void pedir(final String acao, final JSONObject corpo, final Depois depois) {
        aviso.setText("Aguarda...");
        new Thread() {
            public void run() {
                String erro = null;
                JSONObject r = null;
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(
                            "https://identitytoolkit.googleapis.com/v1/accounts:" + acao + "?key=" + chave).openConnection();
                    c.setConnectTimeout(10000);
                    c.setReadTimeout(10000);
                    c.setDoOutput(true);
                    c.setRequestProperty("Content-Type", "application/json");
                    c.setRequestProperty("X-Firebase-Locale", "pt-BR");
                    try (OutputStream o = c.getOutputStream()) {
                        o.write(corpo.toString().getBytes("UTF-8"));
                    }
                    boolean deu = c.getResponseCode() == 200;
                    try (InputStream in = deu ? c.getInputStream() : c.getErrorStream()) {
                        r = new JSONObject(new Scanner(in, "UTF-8").useDelimiter("\\A").next());
                    }
                    if (!deu) erro = traduzir(r.getJSONObject("error").getString("message"));
                } catch (Exception e) {
                    erro = "Sem conexão. Tenta de novo.";
                }
                final String falha = erro;
                final JSONObject resposta = r;
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        if (falha != null) {
                            aviso.setText(falha);
                            return;
                        }
                        try {
                            depois.ok(resposta);
                        } catch (Exception e) {
                            aviso.setText("Deu erro. Tenta de novo.");
                        }
                    }
                });
            }
        }.start();
    }

    private static String traduzir(String m) {
        if (m.startsWith("EMAIL_EXISTS")) return "Esse e-mail já tem conta. Toca em Entrar.";
        if (m.startsWith("INVALID_LOGIN") || m.startsWith("INVALID_PASSWORD") || m.startsWith("EMAIL_NOT_FOUND"))
            return "E-mail ou senha errados.";
        if (m.startsWith("WEAK_PASSWORD")) return "A senha precisa de 6 caracteres ou mais.";
        if (m.startsWith("INVALID_EMAIL")) return "E-mail inválido.";
        if (m.startsWith("TOO_MANY")) return "Muitas tentativas. Espera um pouco.";
        return "Não deu certo (" + m + ")";
    }

    private void autenticar(boolean novo) {
        String e = email.getText().toString().trim(), s = senha.getText().toString();
        if (!e.contains("@") || s.length() < 6) {
            aviso.setText("Coloca o e-mail e uma senha de 6 ou mais.");
            return;
        }
        try {
            JSONObject corpo = new JSONObject().put("email", e).put("password", s).put("returnSecureToken", true);
            pedir(novo ? "signUp" : "signInWithPassword", corpo, new Depois() {
                public void ok(JSONObject r) throws Exception {
                    token = r.getString("idToken");
                    if (r.optString("kind").contains("Signup")) mandarConfirmacao();
                    else conferir();
                }
            });
        } catch (Exception x) {
            aviso.setText("Deu erro. Tenta de novo.");
        }
    }

    private void esperarConfirmacao() {
        entrar.setVisibility(GONE);
        criar.setVisibility(GONE);
        esqueci.setVisibility(GONE);
        confirmei.setVisibility(VISIBLE);
        reenviar.setVisibility(VISIBLE);
    }

    private void mandarConfirmacao() {
        try {
            pedir("sendOobCode", new JSONObject().put("requestType", "VERIFY_EMAIL").put("idToken", token), new Depois() {
                public void ok(JSONObject r) {
                    esperarConfirmacao();
                    aviso.setText("Mandei um link pro teu e-mail. Confirma lá (olha o spam).");
                }
            });
        } catch (Exception x) {
            aviso.setText("Deu erro. Tenta de novo.");
        }
    }

    private void conferir() {
        try {
            pedir("lookup", new JSONObject().put("idToken", token), new Depois() {
                public void ok(JSONObject r) throws Exception {
                    JSONObject u = r.getJSONArray("users").getJSONObject(0);
                    if (u.optBoolean("emailVerified")) {
                        prefs.edit().putString("email", u.getString("email")).apply();
                        ((ViewGroup) getParent()).removeView(Login.this);
                    } else {
                        esperarConfirmacao();
                        aviso.setText("Ainda não confirmou. Abre o link que chegou no e-mail.");
                    }
                }
            });
        } catch (Exception x) {
            aviso.setText("Deu erro. Tenta de novo.");
        }
    }

    private void recuperar() {
        String e = email.getText().toString().trim();
        if (!e.contains("@")) {
            aviso.setText("Escreve o e-mail primeiro.");
            return;
        }
        try {
            pedir("sendOobCode", new JSONObject().put("requestType", "PASSWORD_RESET").put("email", e), new Depois() {
                public void ok(JSONObject r) {
                    aviso.setText("Se a conta existir, chegou um link pra trocar a senha.");
                }
            });
        } catch (Exception x) {
            aviso.setText("Deu erro. Tenta de novo.");
        }
    }
}
