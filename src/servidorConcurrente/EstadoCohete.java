package servidorConcurrente;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import herramientas.*;


// Clase que actua como monitor compartido entre hilos de clientes y el hilo de simulacion 
public class EstadoCohete {

    // Variables Telemetria
    private double altitud;
    private double velocidad;
    private double cantidadCombustible;
    private int etapa;
    private int segundosRestantes;

    // Variables Control
    private EstadoMision estado;
    private final Map<Rol, Boolean> votosSondeo;
    private final Set<Rol> rolesActivos;

    // Constructor
    public EstadoCohete(){
        this.altitud = 0.0;
        this.velocidad = 0.0;
        this.cantidadCombustible = 100.0;
        this.etapa = 1;
        this.segundosRestantes = 10;

        this.estado = EstadoMision.ESPERA;
        this.votosSondeo = new HashMap<>();
        this.rolesActivos = new HashSet<>();
    }


    // GETTERS Y SETTERS
    public synchronized double getAltitud() {
        return altitud;
    }

    public synchronized void setAltitud(double altitud) {
        this.altitud = altitud;
    }

    public synchronized double getVelocidad() {
        return velocidad;
    }

    public synchronized void setVelocidad(double velocidad) {
        this.velocidad = velocidad;
    }

    public synchronized double getCantidadCombustible() {
        return cantidadCombustible;
    }

    public synchronized void setCantidadCombustible(double cantidadCombustible) {
        this.cantidadCombustible = cantidadCombustible;
    }

    public synchronized int getEtapa() {
        return etapa;
    }

    public synchronized void setEtapa(int etapa) {
        this.etapa = etapa;
    }

    public synchronized  int getSegundosRestantes() {
        return segundosRestantes;
    }

    public synchronized void setSegundosRestantes(int segundosRestantes) {
        this.segundosRestantes = segundosRestantes;
    }

    public synchronized EstadoMision getEstado() {
        return estado;
    }

    public synchronized void setEstado(EstadoMision estado) {
        this.estado = estado;
    }

    public synchronized Map<Rol, Boolean> getVotosSondeo() {
        return votosSondeo;
    }

    // Metodos 
    public synchronized boolean asignarRol(Rol rol){
        boolean estaAsigando = false;
        if (rol != null && !rolesActivos.contains(rol)){
            rolesActivos.add(rol);
            estaAsigando =  true;
        }
        return estaAsigando;
    }

    public synchronized void liberalRol(Rol rol){
        if(rol != null){
            rolesActivos.remove(rol);
            votosSondeo.remove(rol);
        }
    }

    public synchronized Set<Rol> getRolesActivos() {
        return rolesActivos;
    }

    public synchronized boolean empezarSondeo(){
        boolean seEmpieza = false;
        if(estado == EstadoMision.ESPERA && rolesActivos.size() >= 2){
            votosSondeo.clear();
            estado = EstadoMision.SONDEO;
            seEmpieza = true;
        }
        return seEmpieza;
    }

    public synchronized boolean registrarVoto(Rol rol, boolean voto){
        boolean estaRegistrado = false;
        if(estado == EstadoMision.SONDEO && rolesActivos.contains(rol)){
            votosSondeo.put(rol, voto);

            // Si se vota negativo, se aborta la ronda de sondeo y se vuelve a reposo
            if(!voto){
                estado = EstadoMision.ESPERA;
            }
            
            estaRegistrado = true;
        }
        return estaRegistrado;
    }

    public synchronized boolean comprobarVotosPositivos(){
        if(estado != EstadoMision.SONDEO || rolesActivos.isEmpty()){
            return false;
        }
        // Comprobamos que todos los roles activos han votado
        if(!votosSondeo.keySet().containsAll(rolesActivos)){
            return false;
        }
        // Comprobamos que todos los votos registrados son positivos
        for(Rol rol : rolesActivos){
            Boolean voto = votosSondeo.get(rol);
            if (voto == null || !voto){
                return false;
            }
        }

        // Todos votan positivo
        estado = EstadoMision.LISTO_DESPEGUE;
        return true;
    }

    public synchronized boolean iniciarCuentaAtras(){
        boolean iniciar = false;
        if(estado == EstadoMision.LISTO_DESPEGUE){
            iniciar = true;
            segundosRestantes = 10;
            estado = EstadoMision.CUENTA_ATRAS;
        }
        return iniciar;
    }

    public synchronized int cuentaAtras(){
        if(estado == EstadoMision.CUENTA_ATRAS){
            if (segundosRestantes > 0) {
            segundosRestantes--;
            } else {
                estado = EstadoMision.VUELO;
            }
        }
        return segundosRestantes;
    }

    public synchronized boolean separarEtapas(){
        boolean separacionCompletada = false;
        if(estado == EstadoMision.VUELO && etapa == 1){
            etapa = 2;
            cantidadCombustible = 100.0;  // Tanque de la 2º etapa lleno
            separacionCompletada = true;
        }
        return separacionCompletada;
    }

    
    public synchronized boolean abortarMision(String razon){
        boolean misionAbortada = false;
        if(estado != EstadoMision.ABORTADA && estado != EstadoMision.COMPLETADA){
            if (estado == EstadoMision.VUELO){ // Si el cohete estaba en vuelo se aborta y acaba la mision
                estado = EstadoMision.ABORTADA;
                misionAbortada = true;
            }else if(estado == EstadoMision.CUENTA_ATRAS || estado == EstadoMision.SONDEO || estado == EstadoMision.LISTO_DESPEGUE){
                estado = EstadoMision.ESPERA;   // Si se aborta sin estar todavia en vuelo, se vuelve a poner en espera
                segundosRestantes = 10;         // para poder volver a lanzarlo
                votosSondeo.clear();
                misionAbortada = true;
            }
            
        }
        return misionAbortada;
    }

    public synchronized void actualizarParametrosVuelo(double altitud, double velocidad, double combustible){
        if(estado == EstadoMision.VUELO){
            this.altitud += altitud;
            this.velocidad += velocidad;
            this.cantidadCombustible = Math.max(0.0, this.cantidadCombustible - combustible);
        }
    }

    public synchronized String toStringTelemetriaVuelo(){
        String telemetria = String.format("TELEM|ALT:%.1f|VEL:%.1f|COMBUSTIBLE:%.1f|ETAPA:%d", altitud, velocidad, cantidadCombustible, etapa);
        return telemetria;
    }

    public synchronized boolean reiniciarMision(){
        boolean estaReiniciada = false;
        if(estado == EstadoMision.ABORTADA || estado == EstadoMision.COMPLETADA){
            altitud = 0.0;
            velocidad = 0.0;
            cantidadCombustible = 100.0;
            etapa = 1;
            segundosRestantes = 10;
            votosSondeo.clear();
            estado = EstadoMision.ESPERA;
            estaReiniciada = true;
        }
        return estaReiniciada;
    }
}
