package com.davidmadrid.literalura.principal;

import com.davidmadrid.literalura.model.*;
import com.davidmadrid.literalura.repository.AutorRepository;
import com.davidmadrid.literalura.repository.LibroRepository;
import com.davidmadrid.literalura.service.ConsumoAPI;
import com.davidmadrid.literalura.service.ConvierteDatos;

import java.util.*;

public class Principal {

    private Scanner teclado = new Scanner(System.in);
    private ConsumoAPI consumoApi = new ConsumoAPI();
    private ConvierteDatos conversor = new ConvierteDatos();
    private final String URL_BASE = "https://gutendex.com/books/";
    private LibroRepository libroRepository;
    private AutorRepository autorRepository;

    public Principal(LibroRepository libroRepository, AutorRepository autorRepository) {
        this.libroRepository = libroRepository;
        this.autorRepository = autorRepository;
    }

    public void muestraElMenu() {
        var opcion = -1;
        while (opcion != 0) {
            var menu = """

                               L I T E R A L U R A

                      1 - Buscar libro por titulo
                      2 - Listar todos los libros
                      3 - Listar todos los autores
                      4 - Listar autores vivos en un año
                      5 - Listar libros por idioma
                      6 - Cantidad de libros por idioma
                      7 - Top 10 libros mas descargados
                      8 - Buscar autor por nombre
                      0 - Salir
                    """;
            System.out.println(menu);
            System.out.print("Selecciona una opcion: ");

            try {
                opcion = teclado.nextInt();
                teclado.nextLine();
            } catch (InputMismatchException e) {
                System.out.println("Por favor ingresa un numero válido.");
                teclado.nextLine();
                continue;
            }

            switch (opcion) {
                case 1:
                    buscarLibroPorTitulo();
                    break;
                case 2:
                    listarTodosLosLibros();
                    break;
                case 3:
                    listarTodosLosAutores();
                    break;
                case 4:
                    listarAutoresVivosEnAnio();
                    break;
                case 5:
                    listarLibrosPorIdioma();
                    break;
                case 6:
                    cantidadDeLibrosPorIdioma();
                    break;
                case 7:
                    top10LibrosMasDescargados();
                    break;
                case 8:
                    buscarAutorPorNombre();
                    break;
                case 0:
                    System.out.println("Cerrando LiterAlura... ¡Hasta pronto!");
                    break;
                default:
                    System.out.println("Opcion invalida. Intenta de nuevo.");
            }
        }
    }

    // 1. Buscar libro por titulo
    private void buscarLibroPorTitulo() {
        System.out.print("\nEscribe el titulo del libro que deseas buscar: ");
        var tituloBuscado = teclado.nextLine();

        // Verificar si ya existe en BD
        Optional<Libro> libroExistente = libroRepository.findByTituloContainsIgnoreCase(tituloBuscado);
        if (libroExistente.isPresent()) {
            System.out.println("\nEl libro ya existe en la base de datos:");
            System.out.println(libroExistente.get());
            return;
        }

        // Consultar API
        String url = URL_BASE + "?search=" + tituloBuscado.replace(" ", "%20");
        String json = consumoApi.obtenerDatos(url);
        RespuestaAPI respuesta = conversor.obtenerDatos(json, RespuestaAPI.class);

        if (respuesta.resultados() == null || respuesta.resultados().isEmpty()) {
            System.out.println("No se encontro ningún libro con ese titulo.");
            return;
        }

        // Tomar el primer resultado
        DatosLibro datosLibro = respuesta.resultados().get(0);

        if (datosLibro.autores() == null || datosLibro.autores().isEmpty()) {
            System.out.println("El libro no tiene autor registrado en la API.");
            return;
        }

        // Solo el primer autor
        DatosAutor datosAutor = datosLibro.autores().get(0);

        // Buscar o crear el autor
        Autor autor = autorRepository.findByNombreContainsIgnoreCase(datosAutor.nombre())
                .orElseGet(() -> {
                    Autor nuevoAutor = new Autor(datosAutor);
                    return autorRepository.save(nuevoAutor);
                });

        // Crear y guardar el libro
        Libro libro = new Libro(datosLibro, autor);
        libroRepository.save(libro);

        System.out.println("\nLibro guardado exitosamente:");
        System.out.println(libro);
    }

    // 2. Listar todos los libros
    private void listarTodosLosLibros() {
        List<Libro> libros = libroRepository.findAll();
        if (libros.isEmpty()) {
            System.out.println("\nNo hay libros registrados aun. Busca alguno primero.");
            return;
        }
        System.out.println("\nLista de todos los libros registrados:");
        libros.forEach(System.out::println);
    }

    // 3. Listar todos los autores
    private void listarTodosLosAutores() {
        List<Autor> autores = autorRepository.findAll();
        if (autores.isEmpty()) {
            System.out.println("\nNo hay autores registrados aun.");
            return;
        }
        System.out.println("\nLista de autores registrados:");
        autores.forEach(System.out::println);
    }

    // 4. Listar autores vivos en un anio
    private void listarAutoresVivosEnAnio() {
        System.out.print("\nIngresa el anio para buscar autores vivos: ");
        try {
            int anio = teclado.nextInt();
            teclado.nextLine();

            List<Autor> autores = autorRepository.autoresVivosEnAnio(anio);
            if (autores.isEmpty()) {
                System.out.println("No se encontraron autores vivos en el anio " + anio + ".");
            } else {
                System.out.println("\nAutores vivos en " + anio + ":");
                autores.forEach(System.out::println);
            }
        } catch (InputMismatchException e) {
            System.out.println("Por favor ingresa un anio válido.");
            teclado.nextLine();
        }
    }

    // 5. Listar libros por idioma
    private void listarLibrosPorIdioma() {
        var menuIdiomas = """
                \nIdiomas disponibles:
                  es - Espanol
                  en - Ingles
                  fr - Frances
                  pt - Portugues
                  de - Aleman
                """;
        System.out.println(menuIdiomas);
        System.out.print("Ingresa el codigo del idioma: ");
        var idioma = teclado.nextLine().trim().toLowerCase();

        List<Libro> libros = libroRepository.findByIdioma(idioma);
        if (libros.isEmpty()) {
            System.out.println("No hay libros registrados en ese idioma.");
        } else {
            System.out.println("\nLibros en idioma '" + idioma + "':");
            libros.forEach(System.out::println);
        }
    }

    // 6. Cantidad de libros por idioma
    private void cantidadDeLibrosPorIdioma() {
        var menuIdiomas = """
                \nIdiomas disponibles:
                  es - Espanol
                  en - Ingles
                  fr - Frances
                  pt - Portugues
                  de - Aleman
                """;
        System.out.println(menuIdiomas);
        System.out.print("Ingresa el codigo del idioma: ");
        var idioma = teclado.nextLine().trim().toLowerCase();

        Long cantidad = libroRepository.contarLibrosPorIdioma(idioma);
        System.out.println("\nCantidad de libros en idioma '" + idioma + "': " + cantidad);
    }

    // 7. Top 10 libros más descargados
    private void top10LibrosMasDescargados() {
        List<Libro> top10 = libroRepository.findTop10ByOrderByNumeroDescargasDesc();
        if (top10.isEmpty()) {
            System.out.println("\nNo hay libros registrados aun.");
            return;
        }
        System.out.println("\nTop 10 libros mas descargados:");
        for (int i = 0; i < top10.size(); i++) {
            Libro libro = top10.get(i);
            System.out.printf("  %d. %s - Descargas: %d%n",
                    i + 1, libro.getTitulo(), libro.getNumeroDescargas());
        }
    }

    // 8. Buscar autor por nombre
    private void buscarAutorPorNombre() {
        System.out.print("\nIngresa el nombre del autor que deseas buscar: ");
        var nombre = teclado.nextLine();

        List<Autor> autores = autorRepository.findByNombreContainingIgnoreCase(nombre);
        if (autores.isEmpty()) {
            System.out.println("No se encontro ningun autor con ese nombre en la base de datos.");
        } else {
            System.out.println("\nAutores encontrados:");
            autores.forEach(System.out::println);
        }
    }
}
