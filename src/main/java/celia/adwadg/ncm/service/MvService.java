package celia.adwadg.ncm.service;

import celia.adwadg.ncm.util.HttpClientUtil;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class MvService {

    public JsonObject getMvDetail(long mvid) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("mvid", String.valueOf(mvid));
        
        return HttpClientUtil.get("mv/detail", params);
    }

    public JsonObject getMvUrl(long id, int r) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(id));
        params.put("r", String.valueOf(r));
        
        return HttpClientUtil.get("mv/url", params);
    }

    public JsonObject getPersonalizedMvs() throws IOException {
        return HttpClientUtil.get("personalized/mv", null);
    }

    public JsonObject getTopMvs(int limit, int offset) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("limit", String.valueOf(limit));
        params.put("offset", String.valueOf(offset));
        
        return HttpClientUtil.get("top/mv", params);
    }

    public JsonObject getMvComments(long mvid, int limit, int offset) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(mvid));
        params.put("limit", String.valueOf(limit));
        params.put("offset", String.valueOf(offset));
        
        return HttpClientUtil.get("comment/mv", params);
    }

    public JsonObject getRelatedMvs(long mvid) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("mvid", String.valueOf(mvid));
        
        return HttpClientUtil.get("simi/mv", params);
    }

    public JsonObject getArtistMvs(long artistId, int limit, int offset) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("id", String.valueOf(artistId));
        params.put("limit", String.valueOf(limit));
        params.put("offset", String.valueOf(offset));
        
        return HttpClientUtil.get("artist/mv", params);
    }

    public JsonObject getMvExclusiveRcmd(int limit, int offset) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("limit", String.valueOf(limit));
        params.put("offset", String.valueOf(offset));
        
        return HttpClientUtil.get("mv/exclusive/rcmd", params);
    }

    public JsonObject getMvFirst() throws IOException {
        return HttpClientUtil.get("mv/first", null);
    }

    public JsonObject getMvSubList(int limit, int offset) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("limit", String.valueOf(limit));
        params.put("offset", String.valueOf(offset));
        
        return HttpClientUtil.get("mv/sublist", params);
    }

    public JsonObject subscribeMv(long mvid, boolean subscribe) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("mvid", String.valueOf(mvid));
        params.put("t", subscribe ? "1" : "0");
        
        return HttpClientUtil.get("mv/sub", params);
    }

    public JsonObject getMvDetailInfo(long mvid) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("mvid", String.valueOf(mvid));
        
        return HttpClientUtil.get("mv/detail/info", params);
    }

    public JsonObject getMvAll(long area, String type, int order, int limit, int offset) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("area", String.valueOf(area));
        params.put("type", type);
        params.put("order", String.valueOf(order));
        params.put("limit", String.valueOf(limit));
        params.put("offset", String.valueOf(offset));
        
        return HttpClientUtil.get("mv/all", params);
    }
}