package servidorConcurrente;
import java.util.Random;

import herramientas.EstadoMision;


public class SimulacionVuelo implements Runnable{

    private final EstadoCohete estadoCohete;
    
    // Constantes físicas de la simulación (por cada segundo / tick)
    private static final double ALTITUD_OBJETIVO = 200.0;        // km para alcanzar órbita
    private static final double UMBRAL_COMBUSTIBLE_BAJO = 20.0;  // % para avisar en etapa 1

    // Constantes Etapa 1
    private static final double INC_ALTITUD_ETAPA1 = 10.0;       // km/s
    private static final double INC_VELOCIDAD_ETAPA1 = 400.0;    // m/s por tick
    private static final double GASTO_COMBUSTIBLE_ETAPA1 = 8.0;         // % por tick

    // Constantes Etapa 2
    private static final double INC_ALTITUD_ETAPA2 = 18.0;       // km/s
    private static final double INC_VELOCIDAD_ETAPA2 = 750.0;    // m/s por tick
    private static final double GASTO_COMBUSTIBLE_ETAPA2 = 4.5;         // % por tick

    // Anomalías
    private static final double PROB_FUGA = 0.05;
    private static final double PROB_PERDIDA_EMPUJE = 0.05;
    private static final int DURACION_ANOMALIA_TICKS = 3;

    private Random random = new Random();
    private int ticksFugaCombustible = 0;
    private int ticksPerdidaEmpuje = 0;
    private int ultimaEtapa = 1;
    


    public SimulacionVuelo(EstadoCohete estadoCohete) {
        this.estadoCohete = estadoCohete;
    }

    @Override
    public void run() {
        synchronized(estadoCohete){  // lo añado como bloque synchronized para que sea atomico de verdad, no sirve solo con los de estadoCohete
            switch (estadoCohete.getEstado()) {
            case EstadoMision.CUENTA_ATRAS:
                ticksFugaCombustible = 0;
                ticksPerdidaEmpuje = 0;
                ultimaEtapa = 1;
                
                int segundosRestantes = estadoCohete.getSegundosRestantes();
                if(segundosRestantes>0){
                    ServidorCentralMision.difundir("[CUENTA ATRAS] T-" + segundosRestantes + " segundos");
                    estadoCohete.cuentaAtras();
                }else{
                    estadoCohete.cuentaAtras();
                    ServidorCentralMision.difundir("[DESPEGUE] T-0! ¡¡DESPEGAMOS!!");
                }
                break;
            
            case EstadoMision.VUELO:
                int etapaActual = estadoCohete.getEtapa();

                if(etapaActual != ultimaEtapa){
                    ticksFugaCombustible = 0;
                    ticksPerdidaEmpuje = 0;
                    ultimaEtapa = etapaActual;
                }
                // Compruebo anomalias
                if (ticksFugaCombustible == 0 && ticksPerdidaEmpuje == 0) {
                    double r = random.nextDouble();
                    if (r < PROB_FUGA) {
                        ticksFugaCombustible = DURACION_ANOMALIA_TICKS;
                        ServidorCentralMision.difundir("[ANOMALIA] Fuga de combustible detectada. Consumo duplicado temporalmente.");
                    } else if (r < PROB_FUGA + PROB_PERDIDA_EMPUJE) {
                        ticksPerdidaEmpuje = DURACION_ANOMALIA_TICKS;
                        ServidorCentralMision.difundir("[ANOMALIA] Perdida parcial de empuje. Rendimiento de motores al 50%.");
                    }
                }

                // Incremento segun la etapa
                double incAltitud = (etapaActual == 1) ? INC_ALTITUD_ETAPA1 : INC_ALTITUD_ETAPA2;
                double incVelocidad = (etapaActual == 1) ? INC_VELOCIDAD_ETAPA1 : INC_VELOCIDAD_ETAPA2;
                double gastoCombustible = (etapaActual == 1) ? GASTO_COMBUSTIBLE_ETAPA1 : GASTO_COMBUSTIBLE_ETAPA2;

                // Añado un factor por el cual a menor combustible(< masa) acelera un poco más
                double factorMasa = 1.0 + (100.0 - estadoCohete.getCantidadCombustible()) / 250.0;  // entre 250 para que solo varie en el intervalo [1, 1.4]
                incAltitud *= factorMasa;
                incVelocidad *= factorMasa;

                // Aplicar perdida combustible
                if (ticksFugaCombustible > 0) {
                    gastoCombustible *= 2.0;
                    ticksFugaCombustible--;
                    if (ticksFugaCombustible == 0) {
                        ServidorCentralMision.difundir("[SISTEMA] Fuga de combustible contenida. Consumo nominal restablecido.");
                    }
                }

                // Aplicar perdida empuje
                if (ticksPerdidaEmpuje > 0) {
                    incAltitud *= 0.5;
                    incVelocidad *= 0.5;
                    ticksPerdidaEmpuje--;
                    if (ticksPerdidaEmpuje == 0) {
                        ServidorCentralMision.difundir("[SISTEMA] Empuje de motores restablecido al 100%.");
                    }
                }

                estadoCohete.actualizarParametrosVuelo(incAltitud, incVelocidad, gastoCombustible);
                ServidorCentralMision.difundirUDP(estadoCohete.toStringTelemetriaVuelo());

                if (estadoCohete.getAltitud() >= ALTITUD_OBJETIVO) {
                    estadoCohete.setEstado(EstadoMision.COMPLETADA);
                    ServidorCentralMision.difundir("[MISION COMPLETADA] Orbita alcanzada: " + ALTITUD_OBJETIVO + " km.");
                } else if (estadoCohete.getCantidadCombustible() <= 0.0) {
                    if (estadoCohete.abortarMision("Combustible agotado")) {
                        ServidorCentralMision.difundir("[ALARMA] ABORTO AUTOMATICO: Combustible agotado. Motores apagados.");
                    }
                } else if (estadoCohete.getEtapa() == 1 && estadoCohete.getCantidadCombustible() <= UMBRAL_COMBUSTIBLE_BAJO) {
                    // Aviso a PROPULSION / DINAMICA para que ejecuten SEPARAR_ETAPAS
                    ServidorCentralMision.difundir("[ALERTA] Combustible bajo en Etapa 1 ("
                            + String.format("%.1f", estadoCohete.getCantidadCombustible()) + "%). Se requiere SEPARAR_ETAPAS.");
                }
                break;
            
            default:
                ticksFugaCombustible = 0;
                ticksPerdidaEmpuje = 0;
                ultimaEtapa = 1;
                break;
        }
        }
    }

}
