package com.csp.lbms.config;

import com.csp.lbms.interceptor.SearchHistoryInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new SearchHistoryInterceptor()).addPathPatterns("/");
	}
}