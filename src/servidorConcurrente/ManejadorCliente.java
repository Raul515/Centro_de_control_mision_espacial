package servidorConcurrente;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;

import herramientas.EstadoMision;
import herramientas.Protocolo;
import herramientas.Rol;

public class ManejadorCliente implements Runnable{

    private Socket s;
    private Rol rolAsignado;
    private final EstadoCohete estadoCohete;

    private PrintWriter salida;
    private BufferedReader entrada;
    
    // UDP
    private InetSocketAddress destinoUDP = null;

    public ManejadorCliente(Socket s, EstadoCohete estadoCohete) {
        this.s = s;
        this.estadoCohete = estadoCohete;
    }

    @Override
    public void run() {
        
        try{
			salida = new PrintWriter(s.getOutputStream(), true); 
            entrada = new BufferedReader(new InputStreamReader(s.getInputStream()));

			enviarMensaje("Conexion Establecida - Centro de control operativo");
            enviarMensaje("Por favor, identificate con: LOGIN <ROL> (Roles disponibles: VUELO, PROPULSION, DINAMICA)");
			

            String linea;
			boolean continuar = true;
				
			while(continuar && (linea = entrada.readLine()) != null) {
                linea = linea.trim();
                if (linea.isEmpty()){
                    continue;
                }
                
                continuar = procesarComando(linea); // Devuelve false cuando es "SALIR" 
				
			}	
		} catch (IOException e) {
			System.err.println("Error comunicación cliente: " + e.getMessage());
        } finally {
            if (rolAsignado != null) {
                estadoCohete.liberalRol(rolAsignado);
                ServidorCentralMision.difundir("[SISTEMA] El operador " + rolAsignado + " se ha desconectado.");
            }
            ServidorCentralMision.eliminarCliente(this);

            try {
                if (s != null && !s.isClosed()){
                    s.close();
                } 
                if(destinoUDP != null){
                    ServidorCentralMision.eliminarClienteUDP(destinoUDP);
                }
            } catch (IOException e) {
                System.err.println("Error al cerrar socket de cliente: " + e.getMessage());
            }
            
        }

    }

    // Getter del rol
    public Rol getRolAsignado() {
        return rolAsignado;
    }

    // Metodo auxiliar para enviar un mensaje
    // Lo hago synchronized para evitar que varios hilos puedan mezclar lineas
    public synchronized void enviarMensaje(String mensaje) {
        if (salida != null) {
            salida.println(mensaje);
        }
    }

    // Metodo auxiliar para procesar los comandos
    private boolean procesarComando(String linea){
        String[] partes = linea.split(Protocolo.separador);
        String comando = partes[0].toUpperCase();

        switch (comando) {
            case Protocolo.CMD_ABORTAR:
                if (rolAsignado != null){
                    boolean abortado = estadoCohete.abortarMision("Orden de abortar emitida por: " + rolAsignado);
                    if(abortado){
                        if (estadoCohete.getEstado() == EstadoMision.ESPERA) {
                            ServidorCentralMision.difundir("[DETENCION] Secuencia cancelada en rampa por " + rolAsignado + ". El cohete vuelve a ESPERA.");
                        } else {
                            ServidorCentralMision.difundir("[ALARMA] MISION ABORTADA EN VUELO por orden de " + rolAsignado + ". Motores apagados.");
                        }
                    }else{
                        enviarMensaje("No hay ninguna secuencia o vuelo activo que abortar (estado actual: " + estadoCohete.getEstado() + ").");
                    }
                }else{
                    enviarMensaje("No estas autenticado, no puedes abortar");
                }
                break;

            case Protocolo.CMD_CUENTA_ATRAS:
                if(rolAsignado == Rol.VUELO){
                    if (estadoCohete.iniciarCuentaAtras()) {
                        ServidorCentralMision.difundir("[LANZAMIENTO] Secuencia de CUENTA ATRAS iniciada por VUELO.");
                    }else{
                        enviarMensaje("No se puede iniciar la cuenta atras (primero debe aprobarse el sondeo Go/No-Go).");
                    }
                }else{
                    enviarMensaje("Permiso denegado: solo el director de VUELO puede iniciar la cuenta atras.");
                }
                break;

            case Protocolo.CMD_INICIAR_SONDEO:
                if(rolAsignado == Rol.VUELO){
                    if(estadoCohete.empezarSondeo()){
                        ServidorCentralMision.difundir("[SONDEO] Ronda Go/No-Go iniciada por VUELO. Emitid voto con: VOTAR GO | VOTAR NOGO");
                    }else{
                        enviarMensaje("No se puede iniciar el sondeo (la mision debe estar en ESPERA y haber al menos 2 operadores conectados).");
                    }
                }else{
                    enviarMensaje("Permiso denegado: solo el director de VUELO puede iniciar el sondeo Go/No-Go.");
                }
                break;

            case Protocolo.CMD_LOGIN:
                if(rolAsignado == null){
                    if(partes.length == 2){
                        try {
                            Rol rolSolicitado = Rol.valueOf(partes[1].toUpperCase());
                            if (estadoCohete.asignarRol(rolSolicitado)) {
                                this.rolAsignado = rolSolicitado;
                                enviarMensaje("LOGIN OK - Rol asignado: " + rolAsignado);
                                ServidorCentralMision.difundir("[SISTEMA] Operador " + rolAsignado + " conectado y en posicion.");
                            } else {
                                enviarMensaje("LOGIN ERROR - El rol " + rolSolicitado + " ya esta ocupado.");
                            }
                        } catch (IllegalArgumentException ex) {
                            enviarMensaje("LOGIN ERROR - Rol no valido. Usa: VUELO, PROPULSION o DINAMICA.");
                        }
                    }else{
                        enviarMensaje("Uso correcto: LOGIN <VUELO|PROPULSION|DINAMICA>");
                    }
                }else{
                    enviarMensaje("Ya estas identificado con el rol: " + rolAsignado);
                }
                break;
            
            case Protocolo.CMD_SALIR:
                enviarMensaje("Sesion finalizada.");
                return false;

            case Protocolo.CMD_SEPARAR_ETAPAS:
                if(rolAsignado == Rol.PROPULSION || rolAsignado == Rol.DINAMICA){
                    boolean separado = estadoCohete.separarEtapas();
                    if(separado){
                        ServidorCentralMision.difundir("[VUELO] Separacion de etapas completada por " + rolAsignado + ". Etapa 2 activa.");
                    }else{
                        enviarMensaje("No se pueden separar las etapas (el cohete no esta en vuelo o ya esta en etapa 2)");
                    }
                }else{
                    enviarMensaje("Solo los directores de PROPULSION y DINAMICA pueden ordenar la separacion de etapas.");
                }   

                break;

            case Protocolo.CMD_TELEMETRIA:
                // Cualquiera puede consultar la telemetría 
                enviarMensaje(estadoCohete.toStringTelemetriaVuelo());
                break;

            case Protocolo.CMD_VOTAR:
                if(rolAsignado != null){
                    if(partes.length == 2){
                        String opcion = partes[1].toUpperCase();
                        if (opcion.equals("GO") || opcion.equals("NOGO")) {
                            boolean esGO = opcion.equals("GO");
                            boolean registrado = estadoCohete.registrarVoto(rolAsignado, esGO);

                            if (registrado) {
                                ServidorCentralMision.difundir("[SONDEO] " + rolAsignado + " vota: " + (esGO ? "GO" : "NO-GO"));
                                if (!esGO) {
                                    ServidorCentralMision.difundir("[SONDEO] Sondeo cancelado por NO-GO. La mision vuelve a ESPERA.");
                                } else if (estadoCohete.comprobarVotosPositivos()) {
                                    ServidorCentralMision.difundir("[SONDEO] Todos los operadores en GO. Estado: LISTO_DESPEGUE. VUELO puede iniciar CUENTA_ATRAS.");
                                }
                            } else {
                                enviarMensaje("No se pudo registrar el voto (no hay ningun sondeo activo).");
                            }
                        } else {
                            enviarMensaje("Opcion no valida, usa GO o NOGO.");
                        }
                    } else {
                        enviarMensaje("Uso correcto: VOTAR GO o VOTAR NOGO");
                    }
                } else {
                    enviarMensaje("Debes identificarte primero con LOGIN.");
                }
                break;
            
            case Protocolo.CMD_REINICIAR:
                if(rolAsignado == Rol.VUELO){
                    if(estadoCohete.reiniciarMision()){
                        ServidorCentralMision.difundir("[SISTEMA] Mision reiniciada por VUELO. Cohete listo en rampa (ESPERA).");
                    }else{
                        enviarMensaje("Solo se puede reiniciar la mision si esta ABORTADA o COMPLETADA.");
                    }
                }else{
                    enviarMensaje("Permiso denegado: solo el director de VUELO puede reiniciar la mision.");
                }
                break;
            
            case Protocolo.CMD_UDP_PORT:
                if (partes.length == 2) {
                    try {
                        int puerto = Integer.parseInt(partes[1]);
                        this.destinoUDP = new InetSocketAddress(s.getInetAddress(), puerto);
                        ServidorCentralMision.registrarClienteUDP(s.getInetAddress(), puerto);
                        enviarMensaje("Cliente UDP conectado en el puerto: " + puerto);
                    } catch (NumberFormatException e) {
                        enviarMensaje("Puerto UDP no valido.");
                    }
                }
                break;
                
            default:
                enviarMensaje(" Comando no reconocido: " + comando); 
                break;
        }

        return true;
    }

}
