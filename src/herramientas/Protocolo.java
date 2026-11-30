package herramientas;

public class Protocolo {

    public static final String separador = " ";

    // --- COMANDOS ENVIADOS POR EL CLIENTE ---
    public static final String CMD_LOGIN = "LOGIN";   
    public static final String CMD_INICIAR_SONDEO = "SONDEAR";       
    public static final String CMD_VOTAR = "VOTAR";       
    public static final String CMD_CUENTA_ATRAS = "CUENTA_ATRAS";       
    public static final String CMD_TELEMETRIA = "TELEMETRIA";       
    public static final String CMD_SEPARAR_ETAPAS = "SEPARAR_ETAPAS";       
    public static final String CMD_ABORTAR = "ABORTAR";       
    public static final String CMD_SALIR = "SALIR";
    public static final String CMD_REINICIAR = "REINICIAR";

    // Para UDP
    public static final String CMD_UDP_PORT = "UDP_PORT";
}
