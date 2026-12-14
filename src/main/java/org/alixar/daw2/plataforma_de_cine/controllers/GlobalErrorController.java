package org.alixar.daw2.plataforma_de_cine.controllers;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class GlobalErrorController {

    private static final Logger logger = LoggerFactory.getLogger(GlobalErrorController.class);

    @RequestMapping("/error")
    public String handleError(HttpServletRequest request, Model model) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);

        int statusCode = 0;
        if (status != null) {
            try {
                statusCode = Integer.parseInt(status.toString());
            } catch (NumberFormatException ignored) {
                statusCode = 0;
            }
        }

        if (statusCode == HttpStatus.FORBIDDEN.value()) {
            logger.warn("Error 403: Acceso denegado.");
            model.addAttribute("errorCode", "403");
            model.addAttribute("errorMessage", "No tienes permisos para acceder a esta página.");
            return "error/403";
        }

        if (statusCode == HttpStatus.NOT_FOUND.value()) {
            logger.warn("Error 404: Página no encontrada.");
            model.addAttribute("errorCode", "404");
            model.addAttribute("errorMessage", "La página que buscas no se ha encontrado.");
            return "error/404";
        }

        if (statusCode == HttpStatus.INTERNAL_SERVER_ERROR.value()) {
            logger.error("Error 500: Error interno del servidor.");
            model.addAttribute("errorCode", "500");
            model.addAttribute("errorMessage", "Ha ocurrido un error interno en el servidor.");
            return "error/500";
        }

        logger.error("Error desconocido (código {}): Redirigiendo a la página de error genérica.", statusCode);
        model.addAttribute("errorCode", statusCode > 0 ? String.valueOf(statusCode) : "Error");
        model.addAttribute("errorMessage", "Ha ocurrido un error inesperado.");
        return "error/generic";
    }
}