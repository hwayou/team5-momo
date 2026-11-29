import java.util.List;

public final class QueryResult {
    public final List<String> columns;
    public final List<List<String>> rows;

    QueryResult(List<String> columns, List<List<String>> rows) {
        this.columns = columns;
        this.rows = rows;
    }
}
