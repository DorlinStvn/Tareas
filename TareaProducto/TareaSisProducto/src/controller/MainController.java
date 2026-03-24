package controller;

import model.Producto;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

public class MainController {

    @FXML
    private TextField txtNombre;

    @FXML
    private TextField txtPrecio;

    @FXML
    private TextField txtCantidad;

    @FXML
    private TableView<Producto> tablaProductos;

    @FXML
    private TableColumn<Producto, String> colNombre;

    @FXML
    private TableColumn<Producto, Double> colPrecio;

    @FXML
    private TableColumn<Producto, Integer> colCantidad;

    @FXML
    private ProgressBar barraCarga;

    @FXML
    private Label lblEstado;

    private ObservableList<Producto> productos = FXCollections.observableArrayList();

    private final String ARCHIVO = "productos.txt";

    @FXML
    public void initialize() {

        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colPrecio.setCellValueFactory(new PropertyValueFactory<>("precio"));
        colCantidad.setCellValueFactory(new PropertyValueFactory<>("cantidad"));

        colPrecio.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double valor, boolean empty) {
                super.updateItem(valor, empty);
                if (empty || valor == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", valor));
                }
            }
        });

        tablaProductos.setItems(productos);

        barraCarga.setProgress(0);
        lblEstado.setText("Listo");

        cargarArchivo();
    }

    @FXML
    private void agregarProducto() {

        String nombre = txtNombre.getText().trim();
        String precioTexto = txtPrecio.getText().trim();
        String cantidadTexto = txtCantidad.getText().trim();

        if (nombre.isEmpty() || precioTexto.isEmpty() || cantidadTexto.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Aviso");
            alert.setHeaderText(null);
            alert.setContentText("Todos los campos son obligatorios");
            alert.showAndWait();
            return;
        }

        try {
            double precio = Double.parseDouble(precioTexto);
            int cantidad = Integer.parseInt(cantidadTexto);

            Producto nuevo = new Producto(nombre, cantidadTexto, precio, cantidad);
            productos.add(nuevo);

            txtNombre.clear();
            txtPrecio.clear();
            txtCantidad.clear();

            lblEstado.setText("Producto agregado");

        } catch (NumberFormatException ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText(null);
            alert.setContentText("Precio y cantidad deben ser numeros");
            alert.showAndWait();
        }
    }

    @FXML
    private void eliminarProducto() {

        Producto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();

        if (seleccionado == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Aviso");
            alert.setHeaderText(null);
            alert.setContentText("Selecciona un producto para eliminar");
            alert.showAndWait();
            return;
        }

        productos.remove(seleccionado);
        lblEstado.setText("Producto eliminado");
    }

    @FXML
    private void guardarArchivo() {

        if (productos.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Aviso");
            alert.setHeaderText(null);
            alert.setContentText("No hay productos para guardar");
            alert.showAndWait();
            return;
        }

        Thread hilo = new Thread(() -> {

            Platform.runLater(() -> {
                barraCarga.setProgress(0);
                lblEstado.setText("Guardando...");
            });

            try (BufferedWriter bw = new BufferedWriter(new FileWriter(ARCHIVO))) {

                int total = productos.size();

                for (int i = 0; i < total; i++) {

                    Producto p = productos.get(i);


                    bw.write(p.getNombre() + "," + p.getPrecio() + "," + p.getCantidad());
                    bw.newLine();

                    Thread.sleep(200);

                    double progreso = (double) (i + 1) / total;

                    Platform.runLater(() -> barraCarga.setProgress(progreso));
                }

                Platform.runLater(() -> lblEstado.setText("Guardado correcto"));

            } catch (IOException | InterruptedException e) {
                Platform.runLater(() -> {
                    lblEstado.setText("Error al guardar");
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Error");
                    alert.setHeaderText(null);
                    alert.setContentText("No se pudo guardar el archivo");
                    alert.showAndWait();
                });
            }
        });

        hilo.setDaemon(true);
        hilo.start();
    }

    @FXML
    private void cargarArchivo() {


        File archivo = new File(ARCHIVO);
        if (!archivo.exists()) {
            lblEstado.setText("No existe productos.txt");
            barraCarga.setProgress(0);
            return;
        }

        Thread hilo = new Thread(() -> {

            ObservableList<Producto> temporal = FXCollections.observableArrayList();

            Platform.runLater(() -> {
                barraCarga.setProgress(0);
                lblEstado.setText("Cargando...");
            });

            try {

                int totalLineas = 0;
                try (BufferedReader contador = new BufferedReader(new FileReader(ARCHIVO))) {
                    while (contador.readLine() != null) {
                        totalLineas++;
                    }
                }

                if (totalLineas == 0) {
                    Platform.runLater(() -> {
                        productos.clear();
                        barraCarga.setProgress(0);
                        lblEstado.setText("Archivo vacio");
                    });
                    return;
                }

                try (BufferedReader br = new BufferedReader(new FileReader(ARCHIVO))) {
                    String linea;
                    int actual = 0;

                    while ((linea = br.readLine()) != null) {

                        String[] partes = linea.split(",");

                        if (partes.length == 3) {
                            String nombre = partes[0];
                            double precio = Double.parseDouble(partes[1]);
                            int cantidad = Integer.parseInt(partes[2]);

                            temporal.add(new Producto(nombre, nombre, precio, cantidad));
                        }

                        actual++;

                        Thread.sleep(200);

                        double progreso = (double) actual / totalLineas;

                        Platform.runLater(() -> {
                            barraCarga.setProgress(progreso);
                            lblEstado.setText("Cargando...");
                        });
                    }
                }

                Platform.runLater(() -> {
                    productos.setAll(temporal);
                    lblEstado.setText("Carga terminada");
                });

            } catch (IOException | InterruptedException | NumberFormatException e) {
                Platform.runLater(() -> {
                    lblEstado.setText("Error al cargar");
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Error");
                    alert.setHeaderText(null);
                    alert.setContentText("No se pudo cargar el archivo");
                    alert.showAndWait();
                });
            }
        });

        hilo.setDaemon(true);
        hilo.start();
    }

    @FXML
    private void limpiarCampos() {
        txtNombre.clear();
        txtPrecio.clear();
        txtCantidad.clear();
        lblEstado.setText("Campos limpios");
    }
}