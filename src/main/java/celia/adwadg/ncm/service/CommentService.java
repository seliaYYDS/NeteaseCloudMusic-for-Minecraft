package celia.adwadg.ncm.service;

import celia.adwadg.ncm.util.HttpClientUtil;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class CommentService {

    public JsonObject getComments(long id, int type, int pageNo, int pageSize, int sortType) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(id));
        params.put("type", String.valueOf(type));
        params.put("pageNo", String.valueOf(pageNo));
        params.put("pageSize", String.valueOf(pageSize));
        params.put("sortType", String.valueOf(sortType));
        
        return HttpClientUtil.get("comment/new", params);
    }

    public JsonObject likeComment(long id, int type, long cid, boolean like) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(id));
        params.put("type", String.valueOf(type));
        params.put("cid", String.valueOf(cid));
        params.put("t", like ? "1" : "0");
        
        return HttpClientUtil.get("comment/like", params);
    }

    public JsonObject addComment(long id, int type, String content) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(id));
        params.put("type", String.valueOf(type));
        params.put("content", content);
        
        return HttpClientUtil.get("comment", params);
    }

    public JsonObject deleteComment(long id, int type, long commentId) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(id));
        params.put("type", String.valueOf(type));
        params.put("commentId", String.valueOf(commentId));
        
        return HttpClientUtil.get("comment", params);
    }

    public JsonObject replyComment(long id, int type, long commentId, String content) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(id));
        params.put("type", String.valueOf(type));
        params.put("commentId", String.valueOf(commentId));
        params.put("content", content);
        
        return HttpClientUtil.get("comment/reply", params);
    }

    public JsonObject getHotComments(long id, int type) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(id));
        params.put("type", String.valueOf(type));
        
        return HttpClientUtil.get("comment/hot", params);
    }

    public JsonObject getFloorComments(long id, int type, long parentCommentId, int limit, int time) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(id));
        params.put("type", String.valueOf(type));
        params.put("parentCommentId", String.valueOf(parentCommentId));
        params.put("limit", String.valueOf(limit));
        params.put("time", String.valueOf(time));
        
        return HttpClientUtil.get("comment/floor", params);
    }

    public JsonObject getCommentEvents(int pagesize, long lasttime) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("pagesize", String.valueOf(pagesize));
        params.put("lasttime", String.valueOf(lasttime));
        
        return HttpClientUtil.get("event", params);
    }

    public JsonObject forwardEvent(String evId, String forwards) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("evId", evId);
        params.put("forwards", forwards);
        
        return HttpClientUtil.get("event/forward", params);
    }

    public JsonObject deleteEvent(String evId) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("evId", evId);
        
        return HttpClientUtil.get("event/del", params);
    }

    public JsonObject shareResource(String id, int type, String msg) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", id);
        params.put("type", String.valueOf(type));
        params.put("msg", msg);
        
        return HttpClientUtil.get("share/resource", params);
    }
}