package com.lims.laboratory.config;

import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class HrDataSourceConfig {
    @Primary
    @Bean(name={"dataSource"})
    @ConfigurationProperties(prefix="spring.datasource.hikari")
    public HikariDataSource dataSource(DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }

    @Bean(name={"hrDataSource"})
    @ConfigurationProperties(prefix="hr-datasource")
    public DataSource hrDataSource() {
        return DataSourceBuilder.create().build();
    }

    @Bean(name={"hrJdbcTemplate"})
    public JdbcTemplate hrJdbcTemplate(@Qualifier(value="hrDataSource") DataSource hrDataSource) {
        return new JdbcTemplate(hrDataSource);
    }

    @Primary
    @Bean(name={"jdbcTemplate"})
    public JdbcTemplate jdbcTemplate(@Qualifier(value="dataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}

