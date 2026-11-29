package kr.ac.knu.team5.momo.community;

public final class FeedPost {
    public final long postId;
    public final String title;
    public final long authorId;
    public final int regionId;
    public final String createdTime;

    FeedPost(long postId, String title, long authorId, int regionId, String createdTime) {
        this.postId = postId;
        this.title = title;
        this.authorId = authorId;
        this.regionId = regionId;
        this.createdTime = createdTime;
    }
}
