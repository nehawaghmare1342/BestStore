package com.demo.controller;

import java.io.InputStream;
import java.nio.file.*;
import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.demo.model.Product;
import com.demo.model.ProductDto;
import com.demo.service.ProductRepository;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/products")
public class ProductController {

	@Autowired
	private ProductRepository repo;

	@GetMapping({ "", "/" })
	public String showProducts(Model model) {
		List<Product> products = repo.findAll(Sort.by(Sort.Direction.ASC, "id"));
		model.addAttribute("products", products);
		return "products/productindex";
	}
	
	@GetMapping("/create")
	public String showCreatePage(Model model) {
		model.addAttribute("productDto", new ProductDto());
		return "products/createProduct";
	}

	
	@PostMapping("/create")
	public String createProduct(@Valid @ModelAttribute("productDto") ProductDto productDto, BindingResult result) {

		if (productDto.getImageFile().isEmpty()) {
			result.addError(new FieldError("productDto", "imageFile", "Image file is required"));
		}

		if (result.hasErrors()) {
			return "products/createProduct";
		}

		MultipartFile image = productDto.getImageFile();
		Date createdAt = new Date();
		String storageFileName = createdAt.getTime() + "_" + image.getOriginalFilename();

		try {
			String uploadDir = "src/main/resources/static/images";
			Path uploadPath = Paths.get(uploadDir);
			if (!Files.exists(uploadPath)) {
				Files.createDirectories(uploadPath);
			}
			try (InputStream inputStream = image.getInputStream()) {
				Files.copy(inputStream, uploadPath.resolve(storageFileName), StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (Exception e) {
			System.out.println("Image upload error: " + e.getMessage());
		}

		Product product = new Product();
		product.setName(productDto.getName());
		product.setBrand(productDto.getBrand());
		product.setCategory(productDto.getCategory());
		product.setPrice(productDto.getPrice());
		product.setDescription(productDto.getDescriptions());
		product.setImageFileName(storageFileName);
		product.setCreatedAt(new java.sql.Date(createdAt.getTime()));

		repo.save(product);
		return "redirect:/products/";
	}


	
	@GetMapping("/products/edit/{id}")
	public String showEditPage(@RequestParam int id, Model model) {
		Product product = repo.findById((int) id).orElseThrow();
		ProductDto dto = new ProductDto();
		dto.setName(product.getName());
		dto.setBrand(product.getBrand());
		dto.setCategory(product.getCategory());
		dto.setPrice(product.getPrice());
		dto.setDescriptions(product.getDescription());
		model.addAttribute("product", product);
		model.addAttribute("productDto", dto);
		return "products/editProduct";
	}

	@PostMapping("/products/delete/{id}")
	public String updateProduct(@RequestParam int id, @Valid @ModelAttribute("productDto") ProductDto productDto,
			BindingResult result, Model model) {

		Product product = repo.findById((int) id).orElseThrow();
		model.addAttribute("product", product);

		if (result.hasErrors()) {
			return "products/editProduct";
		}

		if (!productDto.getImageFile().isEmpty()) {
			String uploadDir = "src/main/resources/static/images";
			Path oldImagePath = Paths.get(uploadDir, product.getImageFileName());
			try {
				Files.deleteIfExists(oldImagePath);
			} catch (Exception e) {
				System.out.println("Old image delete error: " + e.getMessage());
			}

			MultipartFile image = productDto.getImageFile();
			String storageFileName = new Date().getTime() + "_" + image.getOriginalFilename();

			try (InputStream inputStream = image.getInputStream()) {
				Files.copy(inputStream, Paths.get(uploadDir, storageFileName), StandardCopyOption.REPLACE_EXISTING);
				product.setImageFileName(storageFileName);
			} catch (Exception e) {
				System.out.println("Image update error: " + e.getMessage());
			}
		}

		product.setName(productDto.getName());
		product.setBrand(productDto.getBrand());
		product.setCategory(productDto.getCategory());
		product.setPrice(productDto.getPrice());
		product.setDescription(productDto.getDescriptions());

		repo.save(product);
		return "redirect:/products/";
	}

	@GetMapping("/delete")
	public String deleteProduct(@RequestParam int id) {
		Product product = repo.findById((int) id).orElseThrow();
		try {
			Path imagePath = Paths.get("src/main/resources/static/images", product.getImageFileName());
			Files.deleteIfExists(imagePath);
		} catch (Exception e) {
			System.out.println("Delete image error: " + e.getMessage());
		}
		repo.delete(product);
		return "redirect:/products/";
	}

	
}