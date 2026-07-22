package com.csp.lbms.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;
import java.util.ArrayList;
import java.util.List;

public class SearchHistoryInterceptor implements HandlerInterceptor {

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {

		String keyword = request.getParameter("keyword");
		if (keyword != null && !keyword.isBlank()) {
			HttpSession session = request.getSession();

			@SuppressWarnings("unchecked")
			List<String> history = (List<String>) session.getAttribute("searchHistory");

			if (history == null)
				history = new ArrayList<>();

			// ✅ Keep last 5 unique searches
			history.remove(keyword);
			history.add(0, keyword);
			if (history.size() > 5)
				history = history.subList(0, 5);

			session.setAttribute("searchHistory", history);
		}
		return true;
	}
}