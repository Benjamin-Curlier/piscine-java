package fr.piscine.taches;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ErreursHttp {
    @ExceptionHandler(TacheIntrouvable.class)
    public ProblemDetail introuvable(TacheIntrouvable e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalide(MethodArgumentNotValidException e) {
        boolean titre = e.getBindingResult().hasFieldErrors("titre");
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, titre
            ? "Le titre doit contenir du texte et compter au maximum 120 caractères."
            : "Le statut doit valoir A_FAIRE ou FAITE.");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ProblemDetail formatInvalide() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
            "Vérifiez le JSON, le numéro et le statut (A_FAIRE ou FAITE).");
    }
}
