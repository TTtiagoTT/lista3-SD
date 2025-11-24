/*tiago soucek e rafael kendy*/

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class Peer implements IMensagem {

	ArrayList<PeerLista> alocados;
	private Registry servidorRegistro; // Referência para o registro
	private String meuNome; // Nome deste peer
	private IMensagem stubConectado; // O peer remoto com quem estamos falando
	private JFrame frame;
	private JList<String> listaPeersUI;
	private DefaultListModel<String> listModel;
	private JTextArea logArea;

	public Peer() {
		alocados = new ArrayList<>();
	}


	@Override
	public Mensagem enviar(Mensagem mensagem) throws RemoteException {
		Mensagem resposta;
		try {
			log("Mensagem recebida: " + mensagem.getMensagem());
			resposta = new Mensagem(parserJSON(mensagem.getMensagem()));
		} catch (Exception e) {
			e.printStackTrace();
			resposta = new Mensagem("{\n" + "\"result\": false\n" + "}");
		}
		return resposta;
	}

	public String parserJSON(String json) {
		String result = "false";
		String fortune = "-1";

		try {
			String[] v = json.split(":");
			String[] v1 = v[1].split("\"");

			if (v1[1].equals("write")) {
				String [] p = json.split("\\[");
				String [] p1 = p[1].split("]");
				String [] p2 = p1[0].split("\"");
				fortune = p2[1];

				// Write in file
				Principal pv2 = new Principal();
				pv2.write(fortune);
				log("Escrevi nova fortuna: " + fortune);
			} else if (v1[1].equals("read")) {
				// Read file
				Principal pv2 = new Principal();
				fortune = pv2.read();
				log("Li fortuna para enviar.");
			}
			result = "{\n" + "\"result\": \"" + fortune + "\"" + "}";
		} catch (Exception e) {
			log("Erro no parser JSON: " + e.getMessage());
		}

		return result;
	}


	public void iniciar(){
		try {
			try {
				servidorRegistro = LocateRegistry.createRegistry(1099);
			} catch (java.rmi.server.ExportException e){
				System.out.print("Registro jah iniciado. Usar o ativo.\n");
				servidorRegistro = LocateRegistry.getRegistry();
			}

			List<PeerLista> listaPeers = new ArrayList<>();
			for(PeerLista peer : PeerLista.values()) listaPeers.add(peer);

			String [] listaAlocadosNoRMI = servidorRegistro.list();
			SecureRandom sr = new SecureRandom();
			PeerLista peerEnum = listaPeers.get(sr.nextInt(listaPeers.size()));

			boolean repetido = true;
			int tentativas = 0;

			while(repetido && tentativas < listaPeers.size() + 2){
				repetido = false;
				for(String nomeAtivo : listaAlocadosNoRMI){
					if(nomeAtivo.equals(peerEnum.getNome())){
						repetido = true;
						peerEnum = listaPeers.get(sr.nextInt(listaPeers.size()));
						break;
					}
				}
				tentativas++;
			}

			if(repetido) {
				JOptionPane.showMessageDialog(null, "Todos os peers estão ocupados!");
				System.exit(1);
			}

			this.meuNome = peerEnum.getNome();

			IMensagem skeleton = (IMensagem) UnicastRemoteObject.exportObject(this, 0);
			servidorRegistro.rebind(meuNome, skeleton);

			System.out.println(meuNome + " registrado e pronto.");

			SwingUtilities.invokeLater(() -> criarGUI());

		} catch(Exception e) {
			e.printStackTrace();
			JOptionPane.showMessageDialog(null, "Erro fatal: " + e.getMessage());
		}
	}


	private void criarGUI() {
		frame = new JFrame("Sistema P2P - Eu sou: " + meuNome);
		frame.setSize(500, 400);
		frame.setLayout(new BorderLayout());

		JPanel topPanel = new JPanel(new BorderLayout());
		listModel = new DefaultListModel<>();
		listaPeersUI = new JList<>(listModel);
		JScrollPane scrollPane = new JScrollPane(listaPeersUI);
		scrollPane.setBorder(BorderFactory.createTitledBorder("Peers Disponíveis (Requisito 2)"));

		JButton btnAtualizar = new JButton("Atualizar Lista");
		btnAtualizar.addActionListener(e -> atualizarListaPeers());

		JButton btnConectar = new JButton("Conectar no Selecionado");
		btnConectar.addActionListener(e -> conectarNoPeer());

		JPanel menuPanel = new JPanel(new GridLayout(1, 2));
		menuPanel.add(btnAtualizar);
		menuPanel.add(btnConectar);

		topPanel.add(scrollPane, BorderLayout.CENTER);
		topPanel.add(menuPanel, BorderLayout.SOUTH);

		JPanel actionPanel = new JPanel(new GridLayout(2, 1));
		JButton btnRead = new JButton("Ler Fortuna (Read)");
		JButton btnWrite = new JButton("Escrever Fortuna (Write)");

		btnRead.addActionListener(e -> acaoLer());
		btnWrite.addActionListener(e -> acaoEscrever());

		actionPanel.add(btnRead);
		actionPanel.add(btnWrite);
		actionPanel.setBorder(BorderFactory.createTitledBorder("Ações"));

		logArea = new JTextArea();
		logArea.setEditable(false);
		JScrollPane logScroll = new JScrollPane(logArea);
		logScroll.setBorder(BorderFactory.createTitledBorder("Log de Execução"));

		frame.add(topPanel, BorderLayout.NORTH);
		frame.add(actionPanel, BorderLayout.CENTER);
		frame.add(logScroll, BorderLayout.SOUTH);

		frame.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				realizarUnbind();
			}
		});

		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frame.setVisible(true);

		atualizarListaPeers();
	}

	private void atualizarListaPeers() {
		try {
			listModel.clear();
			String[] ativos = servidorRegistro.list();
			for (String p : ativos) {
				if (!p.equals(meuNome)) {
					listModel.addElement(p);
				}
			}
		} catch (Exception e) {
			log("Erro ao listar peers: " + e.getMessage());
		}
	}

	private void conectarNoPeer() {
		String alvo = listaPeersUI.getSelectedValue();
		if (alvo == null) {
			JOptionPane.showMessageDialog(frame, "Selecione um peer na lista!");
			return;
		}
		try {
			stubConectado = (IMensagem) servidorRegistro.lookup(alvo);
			log("Conectado com sucesso ao " + alvo);
			JOptionPane.showMessageDialog(frame, "Conectado ao " + alvo);
		} catch (Exception e) {
			log("Erro ao conectar: " + e.getMessage());
		}
	}

	private void acaoLer() {
		if (stubConectado == null) {
			JOptionPane.showMessageDialog(frame, "Conecte-se a um peer primeiro!");
			return;
		}
		try {
			Mensagem msg = new Mensagem("", "1");
			Mensagem resp = stubConectado.enviar(msg);
			log("Resposta do Peer: " + resp.getMensagem());
			JOptionPane.showMessageDialog(frame, "Fortuna recebida:\n" + resp.getMensagem());
		} catch (Exception e) {
			log("Erro ao ler: " + e.getMessage());
		}
	}

	private void acaoEscrever() {
		if (stubConectado == null) {
			JOptionPane.showMessageDialog(frame, "Conecte-se a um peer primeiro!");
			return;
		}
		String novaFortuna = JOptionPane.showInputDialog(frame, "Digite a nova fortuna:");
		if (novaFortuna != null && !novaFortuna.trim().isEmpty()) {
			try {
				Mensagem msg = new Mensagem(novaFortuna, "2"); // Opção 2 = Write
				Mensagem resp = stubConectado.enviar(msg);
				log("Envio confirmado: " + resp.getMensagem());
			} catch (Exception e) {
				log("Erro ao escrever: " + e.getMessage());
			}
		}
	}

	private void realizarUnbind() {
		try {
			servidorRegistro.unbind(meuNome);
			System.out.println("Unbind realizado para " + meuNome);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	private void log(String texto) {
		logArea.append(texto + "\n");
		logArea.setCaretPosition(logArea.getDocument().getLength());
	}

	public static void main(String[] args) {
		Peer servidor = new Peer();
		servidor.iniciar();
	}
}