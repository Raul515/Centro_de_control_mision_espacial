package cliente;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

import herramientas.Protocolo;

public class EnviarComandos implements Runnable{
    
    private Socket s;
    private int puertoUDP;

    public EnviarComandos(Socket s) {
        this.s = s;
    }

    public EnviarComandos(Socket s, int puertoUDP) {
        this.s = s;
        this.puertoUDP = puertoUDP;
    }

    @Override
    public void run() {
        
        try(PrintWriter  pw = new PrintWriter(s.getOutputStream(), true);
            Scanner sc = new Scanner(System.in)) {

            pw.println(Protocolo.CMD_UDP_PORT + Protocolo.separador + puertoUDP);
            mostrarMenu();
            boolean conectado = true;

            while (conectado) {
                String opcion = sc.nextLine().trim();
                boolean comandoEnviado = false;

                switch (opcion) {
                    case "0":
                        mostrarMenu();
                        break;
                    
                    case "1":
                        comandoEnviado = elegirRolYEnviar(sc, pw); // Devuelve true si envio LOGIN, false si cancelo
                        break;

                    case "2":
                        pw.println(Protocolo.CMD_INICIAR_SONDEO);
                        comandoEnviado = true;
                        break;

                    case "3":
                        pw.println(Protocolo.CMD_VOTAR + Protocolo.separador + "GO");
                        comandoEnviado = true;
                        break;

                    case "4":
                        pw.println(Protocolo.CMD_VOTAR + Protocolo.separador + "NOGO");
                        comandoEnviado = true;
                        break;

                    case "5":
                        pw.println(Protocolo.CMD_CUENTA_ATRAS);
                        comandoEnviado = true;
                        break;

                    case "6":
                        pw.println(Protocolo.CMD_SEPARAR_ETAPAS);
                        comandoEnviado = true;
                        break;

                    case "7":
                        pw.println(Protocolo.CMD_TELEMETRIA);
                        comandoEnviado = true;
                        break;

                    case "8":
                        pw.println(Protocolo.CMD_ABORTAR);
                        comandoEnviado = true;
                        break;

                    case "9":
                        pw.println(Protocolo.CMD_REINICIAR);
                        comandoEnviado = true;
                        break;

                    case "10":
                        pw.println(Protocolo.CMD_SALIR);
                        conectado = false;
                        break;
                    
                    case "":
                        // Si nos equivocamos pulsando enter no hace nada
                        break;

                    default:
                        System.out.println("Opción incorrecta. ¿Que quieres hacer? Introduce un numero del 0 al 10 (0 para ver el menu):");
                        break;
                }

                if (comandoEnviado) {
                    try {
                        Thread.sleep(150); // Damos un pequeño margen para que RecibirMensajes imprima la respuesta del servidor
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    System.out.println("¿Que quieres hacer ahora? (Introduce numero, 0 para ver el menu):");
                }

            }  
        } catch (IOException e) {
            System.err.println("Error al enviar comandos al servidor: " + e.getMessage());
        }

    }

    public void mostrarMenu(){
        System.out.println("\n--- MENÚ COMANDOS DISPONIBLES ---");
        System.out.println("0.- Volver a mostrar menu");
        System.out.println("1.- Identificarse / Login (VUELO, PROPULSION o DINAMICA)");
        System.out.println("2.- Iniciar Sondeo Go/No-Go (Solo VUELO)");
        System.out.println("3.- Votar en el Sondeo \"GO\" (Todos)");
        System.out.println("4.- Votar en el Sondeo \"NOGO\" (Todos)");
        System.out.println("5.- Iniciar Cuenta Atras (Solo VUELO)");
        System.out.println("6.- Separar las Etapas (Solo PROPULSION / DINAMICA)");
        System.out.println("7.- Recibir la Telemetria del Cohete (Todos)");
        System.out.println("8.- Abortar Mision (Todos)");
        System.out.println("9.- Reiniciar Mision (Solo VUELO)");
        System.out.println("10.- Salir.");
        System.out.println("¿Que quieres hacer? Introduce el numero de opcion:");
    }

    public boolean elegirRolYEnviar(Scanner sc, PrintWriter pw){
        boolean opcionElegida = false;
        boolean rolSeleccionado = false;

        while(!opcionElegida){
            System.out.println("\n--- SELECCIONA TU ROL ---");
            System.out.println("1.- VUELO (Director de Vuelo)");
            System.out.println("2.- PROPULSION (Director de Propulsion)");
            System.out.println("3.- DINAMICA (Director de Dinamica de Vuelo)");
            System.out.println("0.- Cancelar");
            System.out.println("Elige el numero de rol:");

            String opcionRol = sc.nextLine().trim();

            switch (opcionRol) {
                case "1":
                    pw.println(Protocolo.CMD_LOGIN + Protocolo.separador + "VUELO");
                    opcionElegida = true;
                    rolSeleccionado = true;
                    break;
                case "2":
                    pw.println(Protocolo.CMD_LOGIN + Protocolo.separador + "PROPULSION");
                    opcionElegida = true;
                    rolSeleccionado = true;
                    break;
                case "3":
                    pw.println(Protocolo.CMD_LOGIN + Protocolo.separador + "DINAMICA");
                    opcionElegida = true;
                    rolSeleccionado = true;
                    break;
                case "0":
                    System.out.println("Login cancelado. ¿Que quieres hacer? Introduce un numero (0 para ver el menu):");
                    opcionElegida = true;
                    break;
                default:
                    System.out.println("Opcion no valida. Elige 1, 2, 3 o 0 para cancelar.");
                    break;
            }
        }

        return rolSeleccionado;
    }

    
}
