package es.ercilla.persistencia.dao;

import es.ercilla.persistencia.modelo.Usuario;
import es.ercilla.util.JpaUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.UUID;
import org.mindrot.jbcrypt.BCrypt;
public class UsuarioDAO {

	public Usuario buscarOCrearGoogle(String googleId, String email) {

		EntityManager em = JpaUtil.getEntityManager();
		EntityTransaction transaction = em.getTransaction();

		try {
			transaction.begin();

			Usuario usuario = em.createQuery(
							"SELECT u FROM Usuario u WHERE u.googleId = :googleId",
							Usuario.class)
					.setParameter("googleId", googleId)
					.getResultList()
					.stream()
					.findFirst()
					.orElse(null);

			if (usuario == null) {

				// Evitar apropiarse de una cuenta existente
				if (em.find(Usuario.class, email) != null) {
					transaction.commit();
					return null;
				}

				String password = BCrypt.hashpw(
						UUID.randomUUID().toString(),
						BCrypt.gensalt(12));

				usuario = new Usuario(email, password, "USER");
				usuario.setGoogleId(googleId);

				em.persist(usuario);
			}

			transaction.commit();

			return usuario;

		} catch (Exception e) {
			if (transaction.isActive()) {
				transaction.rollback();
			}

			throw e;

		} finally {
			em.close();
		}
	}

	public Usuario buscar(String nombre) {
		EntityManager entityManager = JpaUtil.getEntityManager();
		EntityTransaction transaction = entityManager.getTransaction();
		Usuario usuario = null;
		try {
			transaction.begin();
			usuario = entityManager.find(Usuario.class, nombre);
			transaction.commit();
		} catch (Exception e) {
			if (transaction.isActive()) {
				transaction.rollback();
			}
			e.printStackTrace();
		} finally {
			entityManager.close();
		}
		return usuario;
	}

	public void crearAdmin(String adminPassword) {
		EntityManager entityManager = JpaUtil.getEntityManager();
		EntityTransaction transaction = entityManager.getTransaction();
		try {
			transaction.begin();
			long total = entityManager.createQuery("SELECT COUNT(u) FROM Usuario u", Long.class).getSingleResult()
					.intValue();
			if (total == 0) {
				entityManager.persist(new Usuario("admin",
						org.mindrot.jbcrypt.BCrypt.hashpw(adminPassword, org.mindrot.jbcrypt.BCrypt.gensalt(12)),
						"ADMIN"));
			}
			transaction.commit();
		} catch (Exception e) {
			if (transaction.isActive()) {
				transaction.rollback();
			}
			e.printStackTrace();
		}

	}
}
