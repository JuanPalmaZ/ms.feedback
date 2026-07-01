package cl.paris.marketplace.ms.feedback.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.paris.marketplace.ms.feedback.dto.FeedbackRequest;
import cl.paris.marketplace.ms.feedback.dto.FeedbackResponse;
import cl.paris.marketplace.ms.feedback.service.FeedbackService;
import jakarta.validation.Valid;

// Anotaciones de la pauta OpenAPI (Swagger)
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.ExampleObject;

@RestController
@RequestMapping("/api/feedback")
@Tag(name = "Feedback", description = "Endpoints para la gestión de reseñas y calificaciones de productos y vendedores")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    // ==========================================
    // ENDPOINTS: ESCRITURA
    // ==========================================
    
    @PostMapping
    @PreAuthorize("hasRole('CLIENTE')") 
    @Operation(
        summary = "Registrar un nuevo feedback",
        description = "Permite a un cliente con rol 'CLIENTE' registrar una reseña y calificación para un producto."
    )
    @ApiResponse(responseCode = "201", description = "Feedback creado exitosamente")
    @ApiResponse(responseCode = "400", description = "Error en el formato de la petición o Token inválido")
    @ApiResponse(responseCode = "500", description = "Error crítico interno del servidor")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        description = "Objeto con los datos de la reseña a registrar",
        content = @io.swagger.v3.oas.annotations.media.Content(
            examples = @ExampleObject(
                name = "Feedback Exitoso",
                summary = "Ejemplo de petición válida",
                value = "{\n  \"productoId\": \"123e4567-e89b-12d3-a456-426614174000\",\n  \"calificacion\": 5,\n  \"comentario\": \"Excelente producto, cumplió con todas mis expectativas.\"\n}"
            )
        )
    )
    public ResponseEntity<?> registrarFeedback(
            @Valid @RequestBody FeedbackRequest request,
            Authentication authentication
    ) {
        try {
            if (authentication.getCredentials() == null) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error Crítico: Identidad no encontrada en el token.");
            }

            UUID clienteId;
            try {
                clienteId = UUID.fromString(authentication.getCredentials().toString());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Error: El formato del Token no es válido.");
            }
            
            FeedbackResponse response = feedbackService.registrarFeedback(request, clienteId);
            return new ResponseEntity<>(response, HttpStatus.CREATED); 

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error procesando la reseña: " + e.getMessage());
        }
    }

    // ==========================================
    // ENDPOINTS: LECTURA PÚBLICA / PRIVADA
    // ==========================================

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')") 
    @Operation(
        summary = "Listar todos los feedbacks",
        description = "Obtiene un listado global de todos los feedbacks registrados. Requiere rol 'ADMIN'."
    )
    @ApiResponse(responseCode = "200", description = "Lista global de feedbacks obtenida correctamente")
    public ResponseEntity<List<FeedbackResponse>> listarTodosLosFeedbacks() {
        return ResponseEntity.ok(feedbackService.listarTodosLosFeedbacks()); 
    }

    // Los productos y su reputación son públicos para cualquier usuario logueado
    @GetMapping("/producto/{productoId}")
    @PreAuthorize("isAuthenticated()") 
    @Operation(
        summary = "Obtener feedback por producto",
        description = "Devuelve todas las reseñas asociadas a un ID de producto específico. Público para usuarios autenticados."
    )
    @ApiResponse(responseCode = "200", description = "Lista de reseñas del producto obtenida correctamente")
    public ResponseEntity<List<FeedbackResponse>> obtenerFeedbackPorProducto(@PathVariable UUID productoId) {
        return ResponseEntity.ok(feedbackService.obtenerFeedbackPorProducto(productoId));
    }

    @GetMapping("/vendedor/{vendedorId}")
    @PreAuthorize("isAuthenticated()") 
    @Operation(
        summary = "Obtener feedback por vendedor",
        description = "Devuelve todas las reseñas asociadas a los productos que pertenecen a un vendedor específico. Público para usuarios autenticados."
    )
    @ApiResponse(responseCode = "200", description = "Lista de reseñas del vendedor obtenida correctamente")
    public ResponseEntity<List<FeedbackResponse>> obtenerFeedbackPorVendedor(@PathVariable UUID vendedorId) {
        return ResponseEntity.ok(feedbackService.obtenerFeedbackPorVendedor(vendedorId));
    }

    // Solo tú (o un admin) pueden ver tu historial de reseñas
    @GetMapping("/cliente/{clienteId}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('CLIENTE') and #clienteId.toString() == authentication.credentials)")
    @Operation(
        summary = "Obtener feedback por cliente",
        description = "Devuelve el historial de reseñas realizadas por un cliente específico. Requiere rol 'ADMIN' o que el ID coincida con el usuario autenticado."
    )
    @ApiResponse(responseCode = "200", description = "Historial de reseñas del cliente obtenido correctamente")
    public ResponseEntity<List<FeedbackResponse>> obtenerFeedbackPorCliente(@PathVariable UUID clienteId) {
        return ResponseEntity.ok(feedbackService.obtenerFeedbackPorCliente(clienteId));
    }
}