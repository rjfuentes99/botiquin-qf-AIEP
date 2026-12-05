package org.example.vista;

import org.example.dao.MedicamentoDAO;
import org.example.modelo.Medicamento;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Pantalla principal del botiquín (ver docs/mockup.md).
 * <pre>
 *  NORTH  -> formulario
 *  CENTER -> tabla de medicamentos
 *  SOUTH  -> botones Agregar / Modificar / Eliminar
 * </pre>
 */
public class VentanaPrincipal extends JFrame {

    private static final String[] COLUMNAS = {
            "ID", "Nombre", "Principio activo", "Uso", "Forma", "Vencimiento"
    };

    private final MedicamentoDAO dao = new MedicamentoDAO();

    /** Cantidad total de medicamentos en el botiquín (sin filtro). */
    private int totalMedicamentos = 0;

    // --- Formulario ---
    private final JTextField txtNombre = new JTextField(20);
    private final JTextField txtPrincipioActivo = new JTextField(20);
    private final JTextField txtUso = new JTextField(20);
    private final JComboBox<String> cbForma = new JComboBox<>(Medicamento.FORMAS);
    /** Formato esperado: AAAA-MM-DD (ej. 2027-05-31). */
    private final JTextField txtVencimiento = new JTextField(10);

    // --- Búsqueda ---
    private final JTextField txtBuscar = new JTextField(25);
    private final JLabel lblEstado = new JLabel(" ");

    // --- Tabla ---
    private final DefaultTableModel modeloTabla = new DefaultTableModel(COLUMNAS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false; // la edición se hace desde el formulario
        }
    };
    private final JTable tabla = new JTable(modeloTabla);

    // --- Botones ---
    private final JButton btnAgregar = new JButton("Agregar");
    private final JButton btnModificar = new JButton("Modificar");
    private final JButton btnEliminar = new JButton("Eliminar");
    private final JButton btnCancelar = new JButton("Cancelar");

    public VentanaPrincipal() {
        super("Botiquín - Medicamentos");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        add(crearFormulario(), BorderLayout.NORTH);
        add(crearPanelCentral(), BorderLayout.CENTER);
        add(crearBotones(), BorderLayout.SOUTH);

        setSize(900, 600);
        setLocationRelativeTo(null);

        cargarTabla();
    }

    // ------------------------------------------------------------------
    // Construcción de la interfaz
    // ------------------------------------------------------------------

    private JPanel crearFormulario() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Datos del medicamento"));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        // Fila 0
        agregarCampo(panel, c, 0, 0, "Nombre:", txtNombre);
        agregarCampo(panel, c, 0, 2, "Principio activo:", txtPrincipioActivo);
        // Fila 1
        agregarCampo(panel, c, 1, 0, "Uso:", txtUso);
        agregarCampo(panel, c, 1, 2, "Forma:", cbForma);
        // Fila 2
        agregarCampo(panel, c, 2, 0, "Vencimiento (AAAA-MM-DD):", txtVencimiento);

        return panel;
    }

    private void agregarCampo(JPanel panel, GridBagConstraints c, int fila, int col,
                              String etiqueta, java.awt.Component campo) {
        c.gridy = fila;
        c.gridx = col;
        c.weightx = 0;
        panel.add(new JLabel(etiqueta), c);
        c.gridx = col + 1;
        c.weightx = 1;
        panel.add(campo, c);
    }

    /** Panel central: búsqueda (arriba) + tabla (centro) + estado (abajo). */
    private JPanel crearPanelCentral() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(crearPanelBusqueda(), BorderLayout.NORTH);
        panel.add(crearTabla(), BorderLayout.CENTER);

        lblEstado.setHorizontalAlignment(JLabel.LEFT);
        panel.add(lblEstado, BorderLayout.SOUTH);
        return panel;
    }

    /** Campo para buscar por nombre o principio activo (filtra mientras se escribe). */
    private JPanel crearPanelBusqueda() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Buscar (nombre o principio activo)"));
        panel.add(new JLabel("Buscar:"));
        panel.add(txtBuscar);

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                aplicarFiltro();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                aplicarFiltro();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                aplicarFiltro();
            }
        });

        return panel;
    }

    private JScrollPane crearTabla() {
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setReorderingAllowed(false);
        // Al seleccionar una fila se copian sus datos al formulario
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                filaSeleccionadaAFormulario();
            }
        });
        return new JScrollPane(tabla);
    }

    private JPanel crearBotones() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8));
        btnAgregar.addActionListener(e -> agregar());
        btnModificar.addActionListener(e -> modificar());
        btnEliminar.addActionListener(e -> eliminar());
        btnCancelar.addActionListener(e -> limpiarFormulario());
        panel.add(btnAgregar);
        panel.add(btnModificar);
        panel.add(btnEliminar);
        panel.add(btnCancelar);
        return panel;
    }

    // ------------------------------------------------------------------
    // Acciones de los botones (a completar)
    // ------------------------------------------------------------------

    /** Botón "Agregar". */
    private void agregar() {
        Medicamento m = leerFormulario();
        if (m == null) {
            return; // faltaba un dato: ya se mostró el aviso
        }
        try {
            // CRUVM-14: no permitir repetidos
            if (dao.existeNombre(m.getNombre())) {
                JOptionPane.showMessageDialog(this,
                        "El medicamento \"" + m.getNombre() + "\" ya está anotado en el botiquín.",
                        "Medicamento repetido", JOptionPane.WARNING_MESSAGE);
                txtNombre.requestFocus();
                return;
            }

            // CRUVM-15: guardar, confirmar y mostrar en la lista
            dao.agregar(m);
            JOptionPane.showMessageDialog(this,
                    "Medicamento \"" + m.getNombre() + "\" guardado correctamente.",
                    "Guardado", JOptionPane.INFORMATION_MESSAGE);
            cargarTabla();
            limpiarFormulario();

        } catch (SQLException ex) {
            mostrarError("No se pudo guardar el medicamento.\n"
                    + "¿Está levantado el contenedor (docker compose up -d)?\n\n" + ex.getMessage());
        }
    }

    /** Botón "Modificar". */
    private void modificar() {
        int id = idSeleccionado();
        if (id < 0) {
            JOptionPane.showMessageDialog(this,
                    "Seleccione un medicamento en la tabla para modificar.",
                    "Sin selección", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Medicamento datos = leerFormulario();
        if (datos == null) {
            return; // ya se mostró el mensaje de validación
        }

        Medicamento editado = new Medicamento(
                id,
                datos.getNombre(),
                datos.getPrincipioActivo(),
                datos.getUso(),
                datos.getForma(),
                datos.getVencimiento()
        );

        try {
            dao.modificar(editado);
            JOptionPane.showMessageDialog(this,
                    "Medicamento \"" + editado.getNombre() + "\" actualizado correctamente.",
                    "Actualizado", JOptionPane.INFORMATION_MESSAGE);
            cargarTabla();
            limpiarFormulario();
        } catch (SQLException ex) {
            mostrarError("No se pudo modificar el medicamento.\n\n" + ex.getMessage());
        }
    }

    /** Botón "Eliminar". */
    private void eliminar() {
        int fila = tabla.getSelectedRow();
        int id = idSeleccionado();
        if (id < 0) {
            JOptionPane.showMessageDialog(this,
                    "Seleccione un medicamento en la tabla para eliminar.",
                    "Sin selección", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String nombre = String.valueOf(modeloTabla.getValueAt(fila, 1));
        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Seguro que desea eliminar \"" + nombre + "\" del botiquín?\n"
                        + "Esta acción no se puede deshacer.",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (respuesta != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            dao.eliminar(id);
            JOptionPane.showMessageDialog(this,
                    "Medicamento \"" + nombre + "\" eliminado correctamente.",
                    "Eliminado", JOptionPane.INFORMATION_MESSAGE);
            cargarTabla();
            limpiarFormulario();
        } catch (SQLException ex) {
            mostrarError("No se pudo eliminar el medicamento.\n\n" + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    /**
     * Recarga la tabla con el listado completo (sin filtro) y actualiza el
     * total de medicamentos. Se usa al abrir la ventana y después de
     * agregar/modificar/eliminar.
     */
    private void cargarTabla() {
        try {
            totalMedicamentos = dao.listar().size();
        } catch (SQLException ex) {
            totalMedicamentos = 0;
            mostrarError("No se pudo cargar la lista de medicamentos.\n"
                    + "¿Está levantado el contenedor (docker compose up -d)?\n\n" + ex.getMessage());
            return;
        }
        aplicarFiltro();
    }

    /**
     * Filtra la tabla según el texto escrito en {@link #txtBuscar} (nombre o
     * principio activo, sin distinguir mayúsculas/minúsculas) y actualiza el
     * mensaje de estado con el total y, si no hay coincidencias, un aviso claro.
     */
    private void aplicarFiltro() {
        String texto = txtBuscar.getText().trim();
        try {
            List<Medicamento> lista = texto.isBlank() ? dao.listar() : dao.buscar(texto);
            mostrarEnTabla(lista);

            if (lista.isEmpty()) {
                lblEstado.setForeground(Color.RED);
                lblEstado.setText("No se encontró ningún medicamento para \"" + texto + "\".");
            } else if (texto.isBlank()) {
                lblEstado.setForeground(Color.DARK_GRAY);
                lblEstado.setText("Total: " + totalMedicamentos + " medicamento(s).");
            } else {
                lblEstado.setForeground(Color.DARK_GRAY);
                lblEstado.setText("Mostrando " + lista.size() + " de " + totalMedicamentos + " medicamento(s).");
            }
        } catch (SQLException ex) {
            mostrarError("No se pudo buscar en la lista de medicamentos.\n\n" + ex.getMessage());
        }
    }

    /** Vuelca una lista de medicamentos en la tabla, reemplazando su contenido. */
    private void mostrarEnTabla(List<Medicamento> lista) {
        modeloTabla.setRowCount(0);
        for (Medicamento m : lista) {
            modeloTabla.addRow(new Object[]{
                    m.getId(),
                    m.getNombre(),
                    m.getPrincipioActivo(),
                    m.getUso(),
                    m.getForma(),
                    m.getVencimiento()
            });
        }
    }

    /** Copia la fila seleccionada al formulario. */
    private void filaSeleccionadaAFormulario() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return;
        }
        txtNombre.setText(String.valueOf(modeloTabla.getValueAt(fila, 1)));
        txtPrincipioActivo.setText(String.valueOf(modeloTabla.getValueAt(fila, 2)));
        txtUso.setText(String.valueOf(modeloTabla.getValueAt(fila, 3)));
        cbForma.setSelectedItem(modeloTabla.getValueAt(fila, 4));
        txtVencimiento.setText(String.valueOf(modeloTabla.getValueAt(fila, 5)));
    }

    /** Id del medicamento seleccionado en la tabla, o -1 si no hay selección. */
    private int idSeleccionado() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? -1 : (int) modeloTabla.getValueAt(fila, 0);
    }

    /**
     * Lee el formulario y revisa que esté completo.
     * Devuelve el Medicamento listo para guardar, o null si falta algo
     * (en ese caso ya avisó al usuario cuál dato falta).
     * También sirve para Modificar (mismas validaciones).
     */
    private Medicamento leerFormulario() {
        String nombre = txtNombre.getText().trim();
        String principioActivo = txtPrincipioActivo.getText().trim();
        String uso = txtUso.getText().trim();
        String forma = (String) cbForma.getSelectedItem();
        String textoFecha = txtVencimiento.getText().trim();

        if (nombre.isEmpty()) {
            return faltaDato("Falta el nombre del medicamento.", txtNombre);
        }
        if (principioActivo.isEmpty()) {
            return faltaDato("Falta el principio activo.", txtPrincipioActivo);
        }
        if (uso.isEmpty()) {
            return faltaDato("Falta indicar para qué sirve (uso).", txtUso);
        }
        if (textoFecha.isEmpty()) {
            return faltaDato("Falta la fecha de vencimiento.", txtVencimiento);
        }

        LocalDate vencimiento;
        try {
            vencimiento = LocalDate.parse(textoFecha);
        } catch (DateTimeParseException ex) {
            return faltaDato("La fecha de vencimiento no es válida.\n"
                    + "Use el formato AAAA-MM-DD, por ejemplo 2027-05-31.", txtVencimiento);
        }

        return new Medicamento(nombre, principioActivo, uso, forma, vencimiento);
    }

    /** Muestra el aviso, pone el cursor en el campo con problema y devuelve null. */
    private Medicamento faltaDato(String mensaje, JTextField campo) {
        JOptionPane.showMessageDialog(this, mensaje, "Dato faltante", JOptionPane.WARNING_MESSAGE);
        campo.requestFocus();
        return null;
    }

    private void limpiarFormulario() {
        txtNombre.setText("");
        txtPrincipioActivo.setText("");
        txtUso.setText("");
        cbForma.setSelectedIndex(0);
        txtVencimiento.setText("");
        tabla.clearSelection();
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
