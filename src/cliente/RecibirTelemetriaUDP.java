package cliente;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;

public class RecibirTelemetriaUDP implements Runnable{

    private DatagramSocket socketUDP;

    public RecibirTelemetriaUDP(DatagramSocket socketUDP) {
        this.socketUDP = socketUDP;
    }

    @Override
    public void run() {
        
        byte buffer[] = new byte[512];
        DatagramPacket paquete = new DatagramPacket(buffer, buffer.length);
        
        while(!socketUDP.isClosed()){
            try {
                paquete.setLength(buffer.length);
                socketUDP.receive(paquete);
                String telemetria = new String(paquete.getData(), 0, paquete.getLength());
                System.out.println("[UDP] - "+ telemetria);
            } catch (SocketException e) { /* Ignoramos */ }
            catch (IOException ex){
                if (!socketUDP.isClosed()) {
                    ex.printStackTrace();
                }
            }

        }
        if(!socketUDP.isClosed()){
            socketUDP.close();
        }
    }
}
