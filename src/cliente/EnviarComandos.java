package cliente;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

import herramientas.Protocolo;

public class EnviarComandos implements Runnable{
    
    private Socket s;

    public EnviarComandos(Socket s) {
        this.s = s;
    }

    @Override
    public void run() {
        
        try(PrintWriter  pw = new PrintWriter(s.getOutputStream(), true);
            Scanner sc = new Scanner(System.in)) {

            mostrarMenu();
            boolean conectado = true;

            while (conectado) {
                int opcion = sc.nextInt();
                sc.nextLine(); // Limpiar buffer

                switch (opcion) {
                    case 0:
                        mostrarMenu();
                        break;
                    
                    case 1:
                        System.out.println("¿Que rol quieres? (VUELO, PROPULSION o DINAMICA)");
                        String rol = sc.nextLine();
                        pw.println(Protocolo.CMD_LOGIN + Protocolo.separador + rol);

                        break;

                    case 2:
                        pw.println(Protocolo.CMD_INICIAR_SONDEO);
                        break;

                    case 3:
                        pw.println(Protocolo.CMD_VOTAR + Protocolo.separador + "GO");
                        break;

                    case 4:
                        pw.println(Protocolo.CMD_VOTAR + Protocolo.separador + "NOGO");
                        break;

                    case 5:
                        pw.println(Protocolo.CMD_CUENTA_ATRAS);
                        break;

                    case 6:
                        pw.println(Protocolo.CMD_SEPARAR_ETAPAS);
                        break;

                    case 7:
                        pw.println(Protocolo.CMD_TELEMETRIA);
                        break;

                    case 8:
                        pw.println(Protocolo.CMD_ABORTAR);
                        break;

                    case 9:
                        pw.println(Protocolo.CMD_SALIR);
                        conectado = false;
                        break;
                    default:
                        System.out.println("Opción incorrecta. (Puedes ver el menu otra vez pulsando 0)");
                        break;
                }
            }  
        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    public void mostrarMenu(){
        System.out.println("\n--- MENÚ COMANDOS DISPONIBLES ---");
        System.out.println("0.- Volver a mostrar menu");
        System.out.println("1.- Loguearme (VUELO, PROPULSION o DINAMICA)");
        System.out.println("2.- Iniciar Sondeo");
        System.out.println("3.- Votar en el Sondeo \"GO\"");
        System.out.println("4.- Votar en el Sondeo \"NOGO\"");
        System.out.println("5.- Iniciar Cuenta Atras");
        System.out.println("6.- Separar las Etapas");
        System.out.println("7.- Recibir la Telemetria del Cohete");
        System.out.println("8.- Abortar Mision");
        System.out.println("9.- Salir.");
    }

    
}
