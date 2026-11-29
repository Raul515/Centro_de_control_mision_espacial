package cliente;

import java.io.IOException;
import java.net.Socket;

public class ClienteMision {

    private static final String HOST = "localhost";
    private static final int PUERTO = 9999;

    public static void main(String[] args) {
        
        try (Socket socket =  new Socket(HOST, PUERTO)) {
            try {
            RecibirMensajes receptor = new RecibirMensajes(socket);
            EnviarComandos emisor = new EnviarComandos(socket);

            Thread hiloReceptor = new Thread(receptor);
            Thread hiloEmisor = new Thread(emisor);

            hiloReceptor.start();
            hiloEmisor.start();

            // Esperamos a que el hilo de enviar termine
            hiloEmisor.join();
            
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        } catch (IOException ex) {
            System.out.println("Error conectando con el Servidor Central de Mision: " + ex.getMessage());
        }

    }

}
