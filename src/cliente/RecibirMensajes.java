package cliente;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;

public class RecibirMensajes implements Runnable{
    
    private Socket s;

    public RecibirMensajes(Socket s) {
        this.s = s;
    }

    @Override
    public void run() {
        
        String mensaje;
        try(BufferedReader br = new BufferedReader(new InputStreamReader(s.getInputStream()))){

            while((mensaje = br.readLine()) != null){                
                System.out.println(mensaje);
            }
        
        System.out.println("\n[SISTEMA] Conexion finalizada por el servidor.");  // Para avisar si el server se cae de repente
            
        } catch (IOException e) {
            if (!s.isClosed()) {
                e.printStackTrace();
            }
        }

    }

    
 
}
