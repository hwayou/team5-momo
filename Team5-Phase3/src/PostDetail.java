public final class PostDetail {
    public final QueryResult post;
    public final QueryResult attachments;
    public final QueryResult comments;

    PostDetail(QueryResult post, QueryResult attachments, QueryResult comments) {
        this.post = post;
        this.attachments = attachments;
        this.comments = comments;
    }
}
