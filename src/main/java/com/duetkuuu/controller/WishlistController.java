package com.duetkuuu.controller;

import com.duetkuuu.entity.enums.WishlistStatus;
import com.duetkuuu.service.WishlistService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public String index(Model model) {
        model.addAttribute("items", wishlistService.findAll());
        model.addAttribute("activeMenu", "wishlist");
        return "wishlist/index";
    }

    @PostMapping
    public String create(@RequestParam String itemName,
                         @RequestParam BigDecimal price,
                         @RequestParam(required = false) String notes,
                         RedirectAttributes redirectAttributes) {
        try {
            wishlistService.create(itemName, price, notes);
            redirectAttributes.addFlashAttribute("successMessage", "Barang berhasil ditambahkan ke Wishlist.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/wishlist";
    }

    @PostMapping("/{id}/update")
    public String update(@PathVariable Long id,
                         @RequestParam String itemName,
                         @RequestParam BigDecimal price,
                         @RequestParam(required = false) String notes,
                         @RequestParam WishlistStatus status,
                         RedirectAttributes redirectAttributes) {
        try {
            wishlistService.update(id, itemName, price, notes, status);
            redirectAttributes.addFlashAttribute("successMessage", "Wishlist berhasil diperbarui.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/wishlist";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        wishlistService.toggleStatus(id);
        redirectAttributes.addFlashAttribute("successMessage", "Status wishlist diperbarui.");
        return "redirect:/wishlist";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        wishlistService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Item wishlist dihapus.");
        return "redirect:/wishlist";
    }
}
