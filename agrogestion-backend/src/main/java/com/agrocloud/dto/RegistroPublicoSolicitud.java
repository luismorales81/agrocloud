package com.agrocloud.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Solicitud de registro público. No incluye roleId: el rol se asigna en servidor.
 */
public class RegistroPublicoSolicitud {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
    private String name;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "El formato del email no es válido")
    private String email;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    @Pattern(
            regexp = "^(?=.*[A-Za-zÁÉÍÓÚÜáéíóúüÑñ])(?=.*\\d).+$",
            message = "La contraseña debe incluir una letra y un número")
    private String password;

    @Size(max = 200, message = "El nombre del establecimiento no puede exceder 200 caracteres")
    private String nombreEstablecimiento;

    @NotEmpty(message = "Elegí al menos un módulo")
    @Size(min = 1, max = 2, message = "En el acceso gratuito podés elegir hasta 2 módulos")
    private List<String> modulos;

    public RegistroPublicoSolicitud() {}

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNombreEstablecimiento() {
        return nombreEstablecimiento;
    }

    public void setNombreEstablecimiento(String nombreEstablecimiento) {
        this.nombreEstablecimiento = nombreEstablecimiento;
    }

    public List<String> getModulos() {
        return modulos;
    }

    public void setModulos(List<String> modulos) {
        this.modulos = modulos;
    }
}
