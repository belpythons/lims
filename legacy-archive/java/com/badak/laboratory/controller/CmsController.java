/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.controller;

import com.badak.laboratory.model.Area;
import com.badak.laboratory.model.DetailArea;
import com.badak.laboratory.model.NewsItem;
import com.badak.laboratory.model.Parameter;
import com.badak.laboratory.model.RoutineSchedule;
import com.badak.laboratory.model.SampleType;
import com.badak.laboratory.model.Shift;
import com.badak.laboratory.model.Substance;
import com.badak.laboratory.model.Worker;
import com.badak.laboratory.repository.AreaRepository;
import com.badak.laboratory.repository.DetailAreaRepository;
import com.badak.laboratory.repository.FeedbackRepository;
import com.badak.laboratory.repository.NewsItemRepository;
import com.badak.laboratory.repository.ParameterRepository;
import com.badak.laboratory.repository.RoutineScheduleRepository;
import com.badak.laboratory.repository.SampleTypeRepository;
import com.badak.laboratory.repository.SubstanceRepository;
import com.badak.laboratory.repository.WorkerRepository;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.NoSuchElementException;

@Controller
@RequestMapping(value={"/admin/cms"})
public class CmsController {
    private final AreaRepository areaRepo;
    private final DetailAreaRepository detailAreaRepo;
    private final SubstanceRepository substanceRepo;
    private final ParameterRepository parameterRepo;
    private final SampleTypeRepository sampleTypeRepo;
    private final WorkerRepository workerRepo;
    private final RoutineScheduleRepository scheduleRepo;
    private final NewsItemRepository newsRepo;
    private final FeedbackRepository feedbackRepo;

    public CmsController(AreaRepository areaRepo, DetailAreaRepository detailAreaRepo, SubstanceRepository substanceRepo, ParameterRepository parameterRepo, SampleTypeRepository sampleTypeRepo, WorkerRepository workerRepo, RoutineScheduleRepository scheduleRepo, NewsItemRepository newsRepo, FeedbackRepository feedbackRepo) {
        this.areaRepo = areaRepo;
        this.detailAreaRepo = detailAreaRepo;
        this.substanceRepo = substanceRepo;
        this.parameterRepo = parameterRepo;
        this.sampleTypeRepo = sampleTypeRepo;
        this.workerRepo = workerRepo;
        this.scheduleRepo = scheduleRepo;
        this.newsRepo = newsRepo;
        this.feedbackRepo = feedbackRepo;
    }

    @GetMapping
    public String index(Model model) {
        model.addAttribute("pageTitle", "CMS Master Data");
        model.addAttribute("countArea", this.areaRepo.count());
        model.addAttribute("countSubstance", this.substanceRepo.count());
        model.addAttribute("countParameter", this.parameterRepo.count());
        model.addAttribute("countSampleType", this.sampleTypeRepo.count());
        model.addAttribute("countWorker", this.workerRepo.count());
        model.addAttribute("countSchedule", this.scheduleRepo.count());
        model.addAttribute("countNews", this.newsRepo.count());
        model.addAttribute("countFeedback", this.feedbackRepo.count());
        model.addAttribute("unreadFeedback", this.feedbackRepo.countByReadFalse());
        return "admin/cms/index";
    }

    @GetMapping(value={"/hierarchy"})
    public String hierarchy(@RequestParam(required=false) Long areaId, @RequestParam(required=false) Long detailAreaId, @RequestParam(required=false) Long substanceId, Model model) {
        model.addAttribute("pageTitle", "CMS Master Data");
        model.addAttribute("areas", this.areaRepo.findAllByOrderBySortOrderAscNameAsc());
        model.addAttribute("selAreaId", areaId);
        model.addAttribute("selDetailAreaId", detailAreaId);
        model.addAttribute("selSubstanceId", substanceId);
        if (areaId != null) {
            model.addAttribute("detailAreas", this.detailAreaRepo.findByAreaIdOrderBySortOrderAscNameAsc(areaId));
        }
        if (detailAreaId != null) {
            model.addAttribute("substances", this.substanceRepo.findByDetailAreaIdOrderBySortOrderAscNameAsc(detailAreaId));
        }
        if (substanceId != null) {
            model.addAttribute("parameters", this.parameterRepo.findBySubstanceIdOrderBySortOrderAscNameAsc(substanceId));
            model.addAttribute("substance", this.substanceRepo.findById(substanceId).orElse(null));
        }
        return "admin/cms/hierarchy";
    }

    @PostMapping(value={"/area/save"})
    public String saveArea(@RequestParam(required=false) Long id, @RequestParam String name, @RequestParam(required=false) String description, @RequestParam(defaultValue="0") Integer sortOrder, RedirectAttributes ra) {
        Area a = id != null ? this.areaRepo.findById(id).orElse(new Area()) : new Area();
        a.setName(name);
        a.setDescription(description);
        a.setSortOrder(sortOrder);
        a.setActive(true);
        Area saved = this.areaRepo.save(a);
        ra.addFlashAttribute("success", "Area tersimpan.");
        return "redirect:/admin/cms/hierarchy?areaId=" + saved.getId();
    }

    @PostMapping(value={"/area/{id}/delete"})
    public String deleteArea(@PathVariable Long id, RedirectAttributes ra) {
        this.tryDelete(() -> this.areaRepo.deleteById(id), ra, "Area");
        return "redirect:/admin/cms/hierarchy";
    }

    @PostMapping(value={"/detail-area/save"})
    public String saveDetailArea(@RequestParam(required=false) Long id, @RequestParam Long areaId, @RequestParam String name, @RequestParam(defaultValue="0") Integer sortOrder, RedirectAttributes ra) {
        DetailArea da = id != null ? this.detailAreaRepo.findById(id).orElse(new DetailArea()) : new DetailArea();
        da.setName(name);
        da.setSortOrder(sortOrder);
        da.setActive(true);
        da.setArea((Area)this.areaRepo.findById(areaId).orElseThrow(NoSuchElementException::new));
        DetailArea saved = this.detailAreaRepo.save(da);
        ra.addFlashAttribute("success", "Detail Area tersimpan.");
        return "redirect:/admin/cms/hierarchy?areaId=" + areaId + "&detailAreaId=" + saved.getId();
    }

    @PostMapping(value={"/detail-area/{id}/delete"})
    public String deleteDetailArea(@PathVariable Long id, @RequestParam Long areaId, RedirectAttributes ra) {
        this.tryDelete(() -> this.detailAreaRepo.deleteById(id), ra, "Detail Area");
        return "redirect:/admin/cms/hierarchy?areaId=" + areaId;
    }

    @PostMapping(value={"/substance/save"})
    public String saveSubstance(@RequestParam(required=false) Long id, @RequestParam Long detailAreaId, @RequestParam Long areaId, @RequestParam String name, @RequestParam(defaultValue="0") Integer sortOrder, RedirectAttributes ra) {
        Substance s = id != null ? this.substanceRepo.findById(id).orElse(new Substance()) : new Substance();
        s.setName(name);
        s.setSortOrder(sortOrder);
        s.setActive(true);
        s.setDetailArea((DetailArea)this.detailAreaRepo.findById(detailAreaId).orElseThrow(NoSuchElementException::new));
        Substance saved = this.substanceRepo.save(s);
        ra.addFlashAttribute("success", "Substance tersimpan.");
        return "redirect:/admin/cms/hierarchy?areaId=" + areaId + "&detailAreaId=" + detailAreaId + "&substanceId=" + saved.getId();
    }

    @PostMapping(value={"/substance/{id}/delete"})
    public String deleteSubstance(@PathVariable Long id, @RequestParam Long areaId, @RequestParam Long detailAreaId, RedirectAttributes ra) {
        this.tryDelete(() -> this.substanceRepo.deleteById(id), ra, "Substance");
        return "redirect:/admin/cms/hierarchy?areaId=" + areaId + "&detailAreaId=" + detailAreaId;
    }

    @PostMapping(value={"/parameter/save"})
    public String saveParameter(@RequestParam(required=false) Long id, @RequestParam Long substanceId, @RequestParam Long areaId, @RequestParam Long detailAreaId, @RequestParam String name, @RequestParam(required=false) String unit, @RequestParam(required=false) Double lowerLimit, @RequestParam(required=false) Double upperLimit, @RequestParam(required=false) String testMethod, @RequestParam(defaultValue="0") Integer sortOrder, RedirectAttributes ra) {
        Parameter p = id != null ? this.parameterRepo.findById(id).orElse(new Parameter()) : new Parameter();
        p.setName(name);
        p.setUnit(unit);
        p.setLowerLimit(lowerLimit);
        p.setUpperLimit(upperLimit);
        p.setTestMethod(testMethod);
        p.setSortOrder(sortOrder);
        p.setActive(true);
        p.setSubstance((Substance)this.substanceRepo.findById(substanceId).orElseThrow(NoSuchElementException::new));
        this.parameterRepo.save(p);
        ra.addFlashAttribute("success", "Parameter tersimpan.");
        return "redirect:/admin/cms/hierarchy?areaId=" + areaId + "&detailAreaId=" + detailAreaId + "&substanceId=" + substanceId;
    }

    @PostMapping(value={"/parameter/{id}/delete"})
    public String deleteParameter(@PathVariable Long id, @RequestParam Long areaId, @RequestParam Long detailAreaId, @RequestParam Long substanceId, RedirectAttributes ra) {
        this.tryDelete(() -> this.parameterRepo.deleteById(id), ra, "Parameter");
        return "redirect:/admin/cms/hierarchy?areaId=" + areaId + "&detailAreaId=" + detailAreaId + "&substanceId=" + substanceId;
    }

    @GetMapping(value={"/sample-types"})
    public String sampleTypes(Model model) {
        model.addAttribute("pageTitle", "CMS Master Data");
        model.addAttribute("items", this.sampleTypeRepo.findAllByOrderBySortOrderAscNameAsc());
        return "admin/cms/sample_types";
    }

    @PostMapping(value={"/sample-types/save"})
    public String saveSampleType(@RequestParam(required=false) Long id, @RequestParam String name, @RequestParam(defaultValue="0") Integer sortOrder, RedirectAttributes ra) {
        SampleType s = id != null ? this.sampleTypeRepo.findById(id).orElse(new SampleType()) : new SampleType();
        s.setName(name);
        s.setSortOrder(sortOrder);
        s.setActive(true);
        this.sampleTypeRepo.save(s);
        ra.addFlashAttribute("success", "Sample Type tersimpan.");
        return "redirect:/admin/cms/sample-types";
    }

    @PostMapping(value={"/sample-types/{id}/delete"})
    public String deleteSampleType(@PathVariable Long id, RedirectAttributes ra) {
        this.tryDelete(() -> this.sampleTypeRepo.deleteById(id), ra, "Sample Type");
        return "redirect:/admin/cms/sample-types";
    }

    @GetMapping(value={"/workers"})
    public String workers(Model model) {
        model.addAttribute("pageTitle", "CMS Master Data");
        model.addAttribute("items", this.workerRepo.findAll());
        return "admin/cms/workers";
    }

    @PostMapping(value={"/workers/save"})
    public String saveWorker(@RequestParam(required=false) Long id, @RequestParam String name, @RequestParam(required=false) String nopeg, @RequestParam(required=false) String section, @RequestParam(required=false) String department, @RequestParam(required=false) String jabatan, RedirectAttributes ra) {
        Worker w = id != null ? this.workerRepo.findById(id).orElse(new Worker()) : new Worker();
        w.setName(name);
        w.setNopeg(nopeg);
        w.setSection(section);
        w.setDepartment(department);
        w.setJabatan(jabatan);
        w.setActive(true);
        this.workerRepo.save(w);
        ra.addFlashAttribute("success", "Worker tersimpan.");
        return "redirect:/admin/cms/workers";
    }

    @PostMapping(value={"/workers/{id}/delete"})
    public String deleteWorker(@PathVariable Long id, RedirectAttributes ra) {
        this.tryDelete(() -> this.workerRepo.deleteById(id), ra, "Worker");
        return "redirect:/admin/cms/workers";
    }

    @GetMapping(value={"/schedules"})
    public String schedules(Model model) {
        model.addAttribute("pageTitle", "CMS Master Data");
        model.addAttribute("items", this.scheduleRepo.findAllByOrderByDayOfWeekAscShiftAsc());
        model.addAttribute("substances", this.substanceRepo.findAll());
        model.addAttribute("days", DayOfWeek.values());
        model.addAttribute("shifts", Shift.values());
        return "admin/cms/schedules";
    }

    @GetMapping(value={"/schedules/params"})
    @ResponseBody
    public List<Map<String, Object>> paramsForSubstance(@RequestParam Long substanceId) {
        ArrayList<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Parameter p : this.parameterRepo.findBySubstanceIdOrderBySortOrderAscNameAsc(substanceId)) {
            LinkedHashMap<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", p.getId());
            m.put("name", p.getName());
            m.put("unit", p.getUnit());
            out.add(m);
        }
        return out;
    }

    @PostMapping(value={"/schedules/save"})
    public String saveSchedule(@RequestParam DayOfWeek dayOfWeek, @RequestParam Shift shift, @RequestParam Long substanceId, @RequestParam(required=false) List<Long> paramIds, RedirectAttributes ra) {
        RoutineSchedule rs = RoutineSchedule.builder().dayOfWeek(dayOfWeek).shift(shift).substance((Substance)this.substanceRepo.findById(substanceId).orElseThrow(NoSuchElementException::new)).active(true).build();
        HashSet<Parameter> params = new HashSet<Parameter>();
        if (paramIds != null) {
            for (Long pid : paramIds) {
                this.parameterRepo.findById(pid).ifPresent(params::add);
            }
        }
        rs.setParameters(params);
        this.scheduleRepo.save(rs);
        ra.addFlashAttribute("success", "Jadwal routine tersimpan.");
        return "redirect:/admin/cms/schedules";
    }

    @PostMapping(value={"/schedules/{id}/delete"})
    public String deleteSchedule(@PathVariable Long id, RedirectAttributes ra) {
        this.tryDelete(() -> this.scheduleRepo.deleteById(id), ra, "Jadwal");
        return "redirect:/admin/cms/schedules";
    }

    @GetMapping(value={"/news"})
    public String news(Model model) {
        model.addAttribute("pageTitle", "CMS Master Data");
        model.addAttribute("items", this.newsRepo.findAllByOrderBySortOrderAscPublishedAtDesc());
        return "admin/cms/news";
    }

    @PostMapping(value={"/news/save"})
    public String saveNews(@RequestParam(required=false) Long id, @RequestParam String title, @RequestParam(required=false) String summary, @RequestParam(required=false) String body, @RequestParam(required=false) String imageUrl, @RequestParam(required=false) String category, @RequestParam(defaultValue="0") Integer sortOrder, @RequestParam(defaultValue="true") boolean active, RedirectAttributes ra) {
        NewsItem n = id != null ? this.newsRepo.findById(id).orElse(new NewsItem()) : new NewsItem();
        n.setTitle(title);
        n.setSummary(summary);
        n.setBody(body);
        n.setImageUrl(imageUrl);
        n.setCategory(category);
        n.setSortOrder(sortOrder);
        n.setActive(active);
        this.newsRepo.save(n);
        ra.addFlashAttribute("success", "Berita tersimpan.");
        return "redirect:/admin/cms/news";
    }

    @PostMapping(value={"/news/{id}/delete"})
    public String deleteNews(@PathVariable Long id, RedirectAttributes ra) {
        this.tryDelete(() -> this.newsRepo.deleteById(id), ra, "Berita");
        return "redirect:/admin/cms/news";
    }

    @GetMapping(value={"/feedback"})
    public String feedback(Model model) {
        model.addAttribute("pageTitle", "CMS Master Data");
        model.addAttribute("items", this.feedbackRepo.findAllByOrderByCreatedAtDesc());
        return "admin/cms/feedback";
    }

    @PostMapping(value={"/feedback/{id}/read"})
    public String markRead(@PathVariable Long id, RedirectAttributes ra) {
        this.feedbackRepo.findById(id).ifPresent(f -> {
            f.setRead(true);
            this.feedbackRepo.save(f);
        });
        return "redirect:/admin/cms/feedback";
    }

    @PostMapping(value={"/feedback/{id}/delete"})
    public String deleteFeedback(@PathVariable Long id, RedirectAttributes ra) {
        this.tryDelete(() -> this.feedbackRepo.deleteById(id), ra, "Feedback");
        return "redirect:/admin/cms/feedback";
    }

    private void tryDelete(Runnable r, RedirectAttributes ra, String label) {
        try {
            r.run();
            ra.addFlashAttribute("success", label + " dihapus.");
        }
        catch (Exception e) {
            ra.addFlashAttribute("error", label + " tidak bisa dihapus (masih dipakai data lain).");
        }
    }
}

