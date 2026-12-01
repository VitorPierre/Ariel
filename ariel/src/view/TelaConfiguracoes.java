package view;

import controller.UsuarioController;
import model.*;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * VIEW: tela "Configurações".
 *  - Todos os usuários: "Meus dados" (nome, login e troca de senha, que exige a senha atual).
 *  - Somente administrador: lista de usuários e botão para criar novos usuários.
 * As regras (login único, tamanho da senha, quem pode criar) estão no UsuarioController;
 * esta tela só coleta os campos e mostra a mensagem de sucesso ou de erro.
 */
public class TelaConfiguracoes extends JPanel {

    private final UsuarioController ctrl;
    private final Usuario eu;                 // usuário logado
    private final Runnable aoAlterarMeusDados;
    private final Runnable aoAlternarTema;

    // ----- meus dados -----
    private final TelaPrincipal.Campo tfNome = new TelaPrincipal.Campo("Nome", 13);
    private final TelaPrincipal.Campo tfLogin = new TelaPrincipal.Campo("login", 13);
    private final CampoSenha pfAtual = new CampoSenha("", 13);
    private final CampoSenha pfNova = new CampoSenha("", 13);
    private final CampoSenha pfConfirma = new CampoSenha("", 13);
    private final JLabel msgMeus = TelaPrincipal.rotulo(" ", Font.BOLD, 12);

    // ----- gestão de usuários (somente administrador) -----
    private final JLabel lblFormUsuario = tituloSecao("NOVO USUÁRIO");
    private final JLabel dicaSenhaUsuario = TelaPrincipal.rotulo(" ", Font.PLAIN, 12);
    private final TelaPrincipal.Campo tfNovoNome = new TelaPrincipal.Campo("Nome e sobrenome", 13);
    private final TelaPrincipal.Campo tfNovoLogin = new TelaPrincipal.Campo("login", 13);
    private final JComboBox<Perfil> cbPerfil = new JComboBox<>(Perfil.values());
    private final CampoSenha pfNovaSenha = new CampoSenha("", 13);
    private final CampoSenha pfNovaConfirma = new CampoSenha("", 13);
    private final JLabel msgNovo = TelaPrincipal.rotulo(" ", Font.BOLD, 12);
    private final JButton btnSalvarUsuario = TelaPrincipal.botaoCinza("+ Criar usuário", 13);
    private final JButton btnNovoUsuario = TelaPrincipal.botaoNeutro("+ Novo usuário", 13);
    private final List<Usuario> lista = new ArrayList<>();
    private final ModeloUsuarios modelo = new ModeloUsuarios();
    private JTable tabelaUsuarios;
    private Usuario usuarioEditando;
    private boolean atualizandoTabela = false;

    public TelaConfiguracoes(UsuarioController ctrl, Usuario eu, Runnable aoAlterarMeusDados) {
        this(ctrl, eu, aoAlterarMeusDados, null);
    }

    public TelaConfiguracoes(UsuarioController ctrl, Usuario eu, Runnable aoAlterarMeusDados, Runnable aoAlternarTema) {
        super(new BorderLayout());
        this.ctrl = ctrl;
        this.eu = eu;
        this.aoAlterarMeusDados = aoAlterarMeusDados;
        this.aoAlternarTema = aoAlternarTema;
        setBackground(Tema.FUNDO);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        cab.setBorder(new EmptyBorder(0, 0, 16, 0));
        cab.add(TelaPrincipal.rotulo("Configurações", Font.BOLD, 30), BorderLayout.WEST);
        add(cab, BorderLayout.NORTH);

        // administrador vê duas colunas (meus dados + usuários); funcionário vê só "meus dados"
        JPanel corpo = new JPanel(new GridLayout(1, eu.ehAdmin() ? 2 : 1, 20, 0));
        corpo.setOpaque(false);
        corpo.add(criarMeusDados());
        if (eu.ehAdmin()) corpo.add(criarUsuarios());
        JPanel alinhado = new JPanel(new BorderLayout());
        alinhado.setOpaque(false);
        alinhado.add(corpo, BorderLayout.NORTH);

        JScrollPane rolConta = new JScrollPane(alinhado, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        rolConta.setBorder(null);
        rolConta.setOpaque(false);
        rolConta.getViewport().setOpaque(false);
        rolConta.getVerticalScrollBar().setUnitIncrement(16);
        add(rolConta, BorderLayout.CENTER);

        atualizar();
    }

    /** Seção com título (DESIGN.md 5 e 6): cartão branco arredondado, rótulo de seção em cima. */
    private JPanel caixa(String titulo) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(TelaPrincipal.BRANCO);
        p.setBorder(new Tema.Arredondada(Tema.BORDA_SECAO, 1, Tema.RAIO_SECAO, 14, 16));
        p.add(tituloSecao(titulo));
        p.add(Box.createVerticalStrut(10));
        return p;
    }

    private static JLabel tituloSecao(String titulo) {
        JLabel t = TelaPrincipal.rotulo(titulo, Font.BOLD, 12);
        t.setFont(Tema.fonteSecao());
        t.setForeground(Tema.TEXTO_SUAVE);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        return t;
    }

    /** Uma linha do formulário: cada campo com o rótulo ACIMA; dois campos dividem a largura. */
    private void linha(JPanel p, String r1, JComponent c1, String r2, JComponent c2) {
        JPanel l = new JPanel(new GridLayout(1, c2 == null ? 1 : 2, 12, 0));
        l.setOpaque(false);
        l.add(Ui.bloco(r1, c1));
        if (c2 != null) l.add(Ui.bloco(r2, c2));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, l.getPreferredSize().height));
        p.add(l);
        p.add(Box.createVerticalStrut(12));
    }

    private void botao(JPanel p, JButton b) {
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, Tema.ALTURA));
        p.add(b);
    }

    private JPanel criarMeusDados() {
        JPanel p = caixa("MEUS DADOS");
        linha(p, "Nome", tfNome, "Nome de usuário (login)", tfLogin);
        JLabel dica = TelaPrincipal.rotulo("Para trocar a senha, preencha os três campos abaixo.", Font.PLAIN, 12);
        dica.setForeground(Tema.TEXTO_SUAVE);
        dica.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(dica);
        p.add(Box.createVerticalStrut(10));
        linha(p, "Senha atual", pfAtual, null, null);
        linha(p, "Nova senha (mín. " + Regras.SENHA_MIN + " caracteres)", pfNova, "Confirmar nova senha", pfConfirma);
        msgMeus.setAlignmentX(Component.LEFT_ALIGNMENT);
        msgMeus.setForeground(Tema.PRIMARIA_ESCURA);
        p.add(msgMeus);
        p.add(Box.createVerticalStrut(8));
        JButton salvar = TelaPrincipal.botaoPrimario("Salvar meus dados", 13);
        botao(p, salvar);
        salvar.addActionListener(e -> salvarMeusDados());
        if (aoAlternarTema != null) {
            p.add(Box.createVerticalStrut(18));
            p.add(tituloSecao("APARÊNCIA"));
            p.add(Box.createVerticalStrut(6));
            JLabel descTema = TelaPrincipal.rotulo(
                    Tema.ehEscuro() ? "O sistema está usando o modo escuro." : "O sistema está usando o modo claro.",
                    Font.PLAIN, 12);
            descTema.setForeground(Tema.TEXTO_SUAVE);
            descTema.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(descTema);
            p.add(Box.createVerticalStrut(8));
            JButton btnTema = TelaPrincipal.botaoSuave(
                    Tema.ehEscuro() ? "Alternar para modo claro" : "Alternar para modo escuro", 13);
            btnTema.setIcon(Tema.iconeTema());
            btnTema.setIconTextGap(8);
            btnTema.addActionListener(e -> aoAlternarTema.run());
            botao(p, btnTema);
        }
        return p;
    }

    private JPanel criarUsuarios() {
        JPanel p = caixa("USUÁRIOS DO SISTEMA");
        JLabel dicaLista = TelaPrincipal.rotulo("Clique em um usuário na lista para editar seus dados ou redefinir a senha.", Font.PLAIN, 12);
        dicaLista.setForeground(Tema.TEXTO_SUAVE);
        dicaLista.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(dicaLista);
        p.add(Box.createVerticalStrut(8));

        tabelaUsuarios = new JTable(modelo);
        TelaClientes.estilizarTabela(tabelaUsuarios, 12, 6);
        tabelaUsuarios.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || atualizandoTabela) return;
            int i = tabelaUsuarios.getSelectedRow();
            selecionarUsuario(i >= 0 && i < lista.size() ? lista.get(i) : null);
        });
        JScrollPane rolagem = Ui.rolagem(tabelaUsuarios);
        rolagem.setAlignmentX(Component.LEFT_ALIGNMENT);
        rolagem.setPreferredSize(new Dimension(100, 150));
        rolagem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        p.add(rolagem);
        p.add(Box.createVerticalStrut(16));

        p.add(lblFormUsuario);
        p.add(Box.createVerticalStrut(6));
        dicaSenhaUsuario.setForeground(Tema.TEXTO_SUAVE);
        dicaSenhaUsuario.setAlignmentX(Component.LEFT_ALIGNMENT);
        dicaSenhaUsuario.setVisible(false);
        p.add(dicaSenhaUsuario);
        p.add(Box.createVerticalStrut(8));
        TelaPrincipal.estilizarCombo(cbPerfil);
        linha(p, "Nome", tfNovoNome, "Nome de usuário (login)", tfNovoLogin);
        linha(p, "Perfil", cbPerfil, null, null);
        linha(p, "Senha (mín. " + Regras.SENHA_MIN + " caracteres)", pfNovaSenha, "Confirmar senha", pfNovaConfirma);
        msgNovo.setAlignmentX(Component.LEFT_ALIGNMENT);
        msgNovo.setForeground(Tema.PRIMARIA_ESCURA);
        p.add(msgNovo);
        p.add(Box.createVerticalStrut(8));

        btnSalvarUsuario.addActionListener(e -> salvarOuCriarUsuario());
        btnNovoUsuario.addActionListener(e -> limparSelecaoUsuario());
        btnNovoUsuario.setVisible(false);
        JPanel botoes = new JPanel(new Ui.WrapLayout(FlowLayout.LEFT, 8, 6));
        botoes.setOpaque(false);
        botoes.setAlignmentX(Component.LEFT_ALIGNMENT);
        botoes.setBorder(new EmptyBorder(0, -8, 0, 0));
        botoes.add(btnSalvarUsuario);
        botoes.add(btnNovoUsuario);
        p.add(botoes);
        return p;
    }

    private void selecionarUsuario(Usuario u) {
        usuarioEditando = u;
        pfNovaSenha.setText("");
        pfNovaConfirma.setText("");
        msgNovo.setText(" ");
        if (u == null) {
            lblFormUsuario.setText("NOVO USUÁRIO");
            dicaSenhaUsuario.setVisible(false);
            tfNovoNome.setText("");
            tfNovoLogin.setText("");
            cbPerfil.setSelectedItem(Perfil.FUNCIONARIO);
            btnSalvarUsuario.setText("+ Criar usuário");
            btnNovoUsuario.setVisible(false);
        } else {
            lblFormUsuario.setText("EDITAR USUÁRIO · " + u.login().toUpperCase());
            dicaSenhaUsuario.setText("Deixe os campos de senha em branco para manter a senha atual.");
            dicaSenhaUsuario.setVisible(true);
            tfNovoNome.setText(u.nome());
            tfNovoLogin.setText(u.login());
            cbPerfil.setSelectedItem(u.perfil());
            btnSalvarUsuario.setText("Salvar alterações");
            btnNovoUsuario.setVisible(true);
        }
        Container pai = btnSalvarUsuario.getParent();
        if (pai != null) { pai.revalidate(); pai.repaint(); }
    }

    private void limparSelecaoUsuario() {
        atualizandoTabela = true;
        if (tabelaUsuarios != null) tabelaUsuarios.clearSelection();
        atualizandoTabela = false;
        selecionarUsuario(null);
        tfNovoNome.requestFocusInWindow();
    }

    /** Volta os campos para os dados atuais (chamado ao abrir a tela). */
    void atualizar() {
        tfNome.setText(eu.nome());
        tfLogin.setText(eu.login());
        pfAtual.setText("");
        pfNova.setText("");
        pfConfirma.setText("");
        msgMeus.setText(" ");
        msgNovo.setText(" ");
        atualizandoTabela = true;
        lista.clear();
        lista.addAll(ctrl.listar());
        modelo.fireTableDataChanged();
        if (tabelaUsuarios != null) {
            int i = lista.indexOf(usuarioEditando);
            if (i >= 0) tabelaUsuarios.setRowSelectionInterval(i, i);
            else { tabelaUsuarios.clearSelection(); usuarioEditando = null; }
        }
        atualizandoTabela = false;
        if (eu.ehAdmin()) selecionarUsuario(usuarioEditando);
    }

    private void salvarMeusDados() {
        try {
            ctrl.alterarMeusDados(eu, tfNome.getText(), tfLogin.getText(),
                    pfAtual.getPassword(), pfNova.getPassword(), pfConfirma.getPassword());
            aoAlterarMeusDados.run();           // atualiza o nome no menu lateral
            atualizar();
            msgMeus.setText("Dados salvos.");
        } catch (RegraNegocioException e) {
            msgMeus.setText("<html>" + e.getMessage().replace("\n", "<br>") + "</html>");
        }
    }

    private void salvarOuCriarUsuario() {
        try {
            if (usuarioEditando == null) {
                Usuario u = ctrl.criar(eu, tfNovoNome.getText(), tfNovoLogin.getText(),
                        pfNovaSenha.getPassword(), pfNovaConfirma.getPassword(), (Perfil) cbPerfil.getSelectedItem());
                limparSelecaoUsuario();
                atualizar();
                msgNovo.setText("Usuário \"" + u.login() + "\" criado.");
            } else {
                Usuario alvo = usuarioEditando;
                ctrl.alterarUsuario(eu, alvo, tfNovoNome.getText(), tfNovoLogin.getText(),
                        (Perfil) cbPerfil.getSelectedItem(), pfNovaSenha.getPassword(), pfNovaConfirma.getPassword());
                if (alvo == eu) aoAlterarMeusDados.run();
                atualizar();
                msgNovo.setText("Dados de \"" + alvo.login() + "\" atualizados.");
            }
        } catch (RegraNegocioException e) {
            msgNovo.setText("<html>" + e.getMessage().replace("\n", "<br>") + "</html>");
        }
    }

    class ModeloUsuarios extends AbstractTableModel {
        private final String[] colunas = {"Nome", "Login", "Perfil"};
        public int getRowCount() { return lista.size(); }
        public int getColumnCount() { return colunas.length; }
        @Override public String getColumnName(int c) { return colunas[c]; }
        public Object getValueAt(int i, int c) {
            Usuario u = lista.get(i);
            return c == 0 ? u.nome() : c == 1 ? u.login() : u.perfil().toString();
        }
    }
}
