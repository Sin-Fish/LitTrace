import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;

public class InspectH2Schema {

    public static void main(String[] args) throws Exception {
        String url = "jdbc:h2:file:./backend/data/aireader;MODE=PostgreSQL;AUTO_SERVER=TRUE";
        try (Connection connection = DriverManager.getConnection(url, "sa", "")) {
            dumpColumnMeta(connection);
            dumpScript(connection);
            dumpConstraints(connection);
        }
    }

    private static void dumpColumnMeta(Connection connection) throws Exception {
        System.out.println("== COLUMN META ==");
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet columns = metaData.getColumns(connection.getCatalog(), null, "PARSE_TASK", "STATUS")) {
            ResultSetMetaData rsMeta = columns.getMetaData();
            while (columns.next()) {
                for (int i = 1; i <= rsMeta.getColumnCount(); i++) {
                    System.out.println(rsMeta.getColumnLabel(i) + "=" + columns.getString(i));
                }
            }
        }
    }

    private static void dumpScript(Connection connection) throws Exception {
        System.out.println("== SCRIPT NODATA ==");
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SCRIPT NODATA")) {
            while (rs.next()) {
                String sql = rs.getString(1);
                if (sql != null && sql.toUpperCase().contains("PARSE_TASK")) {
                    System.out.println(sql);
                }
            }
        }
    }

    private static void dumpConstraints(Connection connection) throws Exception {
        System.out.println("== CONSTRAINTS ==");
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("""
                     select tc.constraint_name, tc.constraint_type, cc.check_clause
                     from information_schema.table_constraints tc
                     left join information_schema.check_constraints cc
                       on tc.constraint_catalog = cc.constraint_catalog
                      and tc.constraint_schema = cc.constraint_schema
                      and tc.constraint_name = cc.constraint_name
                     where upper(tc.table_name) = 'PARSE_TASK'
                     order by tc.constraint_name
                     """)) {
            while (rs.next()) {
                System.out.println(
                        rs.getString("constraint_name") + " | "
                                + rs.getString("constraint_type") + " | "
                                + rs.getString("check_clause")
                );
            }
        }
    }
}
