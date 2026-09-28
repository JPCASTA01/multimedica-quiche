package com.medident.medident.controllers;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Request-local list context; never stores navigation in the user's session. */
public class InventoryNavigation {
    private Integer returnPage;
    private String returnQuery;

    public Integer getReturnPage() { return returnPage; }
    public void setReturnPage(Integer returnPage) { this.returnPage = returnPage; }
    public String getReturnQuery() { return returnQuery; }
    public void setReturnQuery(String returnQuery) { this.returnQuery = returnQuery; }

    /** Both path and queryName come from the controller, never from a return URL. */
    public String url(String path, String queryName) {
        if (returnPage == null && (returnQuery == null || returnQuery.isBlank())) {
            return path;
        }
        String url = path + "?page=" + Math.max(1, returnPage == null ? 1 : returnPage) + "&size=20";
        if (returnQuery != null && !returnQuery.isBlank()) {
            url += "&" + queryName + "=" + URLEncoder.encode(returnQuery, StandardCharsets.UTF_8);
        }
        return url;
    }

    public String redirect(String path, String queryName) {
        return "redirect:" + url(path, queryName);
    }
}
