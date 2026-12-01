package es.ercilla.servlets;

import es.ercilla.autenticacion.config.InicioAplicacion;
import es.ercilla.autenticacion.seguridad.Cookies;
import es.ercilla.autenticacion.seguridad.JwtService;
import es.ercilla.persistencia.dao.UsuarioDAO;
import es.ercilla.persistencia.modelo.Usuario;
import es.ercilla.util.GoogleService;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/google")
public class GoogleServlet extends HttpServlet {

    private final GoogleService googleService = new GoogleService();

    @Override
    protected void doPost(HttpServletRequest req,
                          HttpServletResponse resp) throws IOException {

        // Protección CSRF de Google
        String csrf = req.getParameter("g_csrf_token");
        String csrfCookie = null;

        if (req.getCookies() != null) {
            for (Cookie cookie : req.getCookies()) {
                if (cookie.getName().equals("g_csrf_token")) {
                    csrfCookie = cookie.getValue();
                }
            }
        }

        System.out.println("=== LOGIN GOOGLE ===");
        System.out.println("URL: " + req.getRequestURL());
        System.out.println("CSRF recibido: " + (csrf != null));
        System.out.println("Cookie CSRF: " + (csrfCookie != null));
        System.out.println("Coinciden: " +
                java.util.Objects.equals(csrf, csrfCookie));

        if (csrf == null || csrf.isBlank() || !csrf.equals(csrfCookie)) {
            resp.sendError(403);
            return;
        }

        // Verificar identidad de Google
        GoogleIdToken.Payload datos;

        try {
            String credential = req.getParameter("credential");

            datos = googleService.verificar(credential);

        } catch (Exception e) {
            resp.sendError(401, "Token de Google no válido");
            return;
        }

        String googleId = datos.getSubject();
        String email = datos.getEmail();

        if (!Boolean.TRUE.equals(datos.getEmailVerified())
                || googleId == null || googleId.isBlank()
                || email == null || email.isBlank()
                || email.length() > 80) {

            resp.sendError(401, "Identidad no válida");
            return;
        }

        try {
            System.out.println("1. Identidad de Google verificada");

            UsuarioDAO usuarioDAO = new UsuarioDAO();

            Usuario usuario =
                    usuarioDAO.buscarOCrearGoogle(googleId, email);

            if (usuario == null) {
                resp.sendError(409, "Ya existe una cuenta con ese correo");
                return;
            }

            System.out.println("2. Usuario recuperado: " + usuario.getUsuario());
            System.out.println("3. Rol: " + usuario.getRol());

            JwtService jwt = (JwtService)
                    getServletContext().getAttribute(InicioAplicacion.JWT);

            String token = jwt.generar(
                    usuario.getUsuario(),
                    usuario.getRol(),
                    jwt.nuevoCsrf());

            System.out.println("4. JWT generado: " +
                    (token == null ? "NULL" : token.length()));

            jwt.validar(token);

            System.out.println("5. JWT validado correctamente");

            Cookies.guardar(req, resp, token);

            System.out.println("6. Cookie enviada: " +
                    resp.containsHeader("Set-Cookie"));

            System.out.println("7. Redirigiendo al panel");

            resp.sendRedirect(req.getContextPath() + "/panel");

        } catch (Exception e) {
            e.printStackTrace();
            resp.sendError(500, "Error al registrar o autenticar al usuario");
        }
    }
}