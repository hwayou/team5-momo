package kr.ac.knu.team5.momo.community;

public final class FeedPost {
    public final long postId;
    public final String title;
    public final String body;
    public final int commentCount;
    public final int likeCount;
    public final long authorId;
    public final int regionId;
    public final String createdTime;

    public final String photoUrl;
    public final String cursor;

    FeedPost(long postId, String title, String body, int commentCount, int likeCount,
             long authorId, int regionId, String createdTime, String photoUrl, String sortTime) {
        this.postId = postId;
        this.title = title;
        this.body = body;
        this.commentCount = commentCount;
        this.likeCount = likeCount;
        this.authorId = authorId;
        this.regionId = regionId;
        this.createdTime = createdTime;
        this.photoUrl = photoUrl;
        this.cursor = sortTime + "_" + postId;
    }
}
