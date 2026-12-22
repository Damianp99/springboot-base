package com.crud.springboot_base;

import com.crud.springboot_base.mapper.EntityMapperFactory;
import com.crud.springboot_base.mapper.ModelMapperEntityMapperFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
		"spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
				+ "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration"
})
class SpringbootBaseApplicationTests {

	@Autowired
	private ApplicationContext applicationContext;

	@Test
	@DisplayName("loads context with ModelMapper and EntityMapperFactory beans")
	void contextLoads() {
		assertThat(applicationContext.getBean(ModelMapper.class)).isNotNull();
		assertThat(applicationContext.getBean(EntityMapperFactory.class))
				.isInstanceOf(ModelMapperEntityMapperFactory.class);
	}

}
