package kr.ac.knu.team5.momo.community;

public final class MyActivity {
    public final QueryResult profile;
    public final QueryResult posts;
    public final QueryResult comments;
    public final QueryResult savedPosts;

    MyActivity(QueryResult profile, QueryResult posts, QueryResult comments, QueryResult savedPosts) {
        this.profile = profile;
        this.posts = posts;
        this.comments = comments;
        this.savedPosts = savedPosts;
    }
}
