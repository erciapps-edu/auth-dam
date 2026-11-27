package es.ercilla.util;

import java.util.HashMap;
import java.util.Map;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public class JpaUtil {

    private static final EntityManagerFactory ENTITY_MANAGER_FACTORY;

    static {
        // Obtener la conexión Oracle desde Portainer (sin guardar contraseñas en el WAR)
        Map<String, String> propiedades = new HashMap<>();
        propiedades.put("jakarta.persistence.jdbc.url", obligatorio("ORACLE_JDBC_URL"));
        propiedades.put("jakarta.persistence.jdbc.user", obligatorio("ORACLE_DB_USER"));
        propiedades.put("jakarta.persistence.jdbc.password", obligatorio("ORACLE_DB_PASSWORD"));

        ENTITY_MANAGER_FACTORY = Persistence.createEntityManagerFactory("aplicacionPU", propiedades);
    }

    private static String obligatorio(String nombre) {
        String valor = System.getenv(nombre);
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException("Falta variable de entorno: " + nombre);
        }
        return valor;
    }

    private JpaUtil() { }

    public static EntityManager getEntityManager() {
        return ENTITY_MANAGER_FACTORY.createEntityManager();
    }
}
