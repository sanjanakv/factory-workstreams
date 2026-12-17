package com.example.crm;

import com.example.crm.dto.CompanyRequest;
import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.DealRequest;
import com.example.crm.dto.NoteRequest;
import com.example.crm.model.Stage;
import com.example.crm.service.CompanyService;
import com.example.crm.service.ContactService;
import com.example.crm.service.DealService;
import com.example.crm.service.NoteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Loads sample companies, contacts, deals and notes at startup so the UI has something to show.
 * Goes through the services, so the same validation and integrity rules apply as for the API.
 * Disable with {@code crm.seed=false}.
 */
@Component
@ConditionalOnProperty(name = "crm.seed", havingValue = "true", matchIfMissing = true)
public class SeedDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDataLoader.class);

    private final CompanyService companyService;
    private final ContactService contactService;
    private final DealService dealService;
    private final NoteService noteService;

    public SeedDataLoader(CompanyService companyService, ContactService contactService,
                          DealService dealService, NoteService noteService) {
        this.companyService = companyService;
        this.contactService = contactService;
        this.dealService = dealService;
        this.noteService = noteService;
    }

    @Override
    public void run(String... args) {
        Long acme = company("Acme Robotics", "Manufacturing", "https://acme-robotics.example.com");
        Long northwind = company("Northwind Traders", "Wholesale", "https://northwind.example.com");
        Long globex = company("Globex Health", "Healthcare", "https://globex-health.example.com");
        Long initech = company("Initech Software", "Software", "https://initech.example.com");
        Long blueHarbor = company("Blue Harbor Logistics", "Logistics", "https://blueharbor.example.com");

        Long maria = contact("Maria", "Garcia", "maria.garcia@acme-robotics.example.com", "+1 415 555 0101", acme);
        Long james = contact("James", "Chen", "james.chen@acme-robotics.example.com", "+1 415 555 0102", acme);
        Long priya = contact("Priya", "Patel", "priya.patel@northwind.example.com", "+44 20 7946 0103", northwind);
        Long oliver = contact("Oliver", "Smith", "oliver.smith@globex-health.example.com", "+1 617 555 0104", globex);
        Long sofia = contact("Sofia", "Rossi", "sofia.rossi@globex-health.example.com", null, globex);
        Long daniel = contact("Daniel", "Okafor", "daniel.okafor@initech.example.com", "+1 512 555 0106", initech);
        Long emma = contact("Emma", "Johansson", "emma.johansson@blueharbor.example.com", "+46 8 555 0107", blueHarbor);
        Long liam = contact("Liam", "O'Brien", "liam.obrien@example.com", "+353 1 555 0108", null);
        Long hannah = contact("Hannah", "Weber", "hannah.weber@example.com", null, null);
        Long noah = contact("Noah", "Kim", "noah.kim@example.com", "+1 206 555 0110", null);

        deal("Warehouse automation pilot", "25000", Stage.LEAD, maria);
        deal("Fleet tracking upgrade", "18500", Stage.LEAD, emma);
        deal("Website redesign", "4800", Stage.LEAD, liam);
        deal("Robotic arm maintenance contract", "42000", Stage.QUALIFIED, james);
        deal("Patient portal integration", "36000", Stage.QUALIFIED, oliver);
        deal("ERP migration", "120000", Stage.PROPOSAL, daniel);
        deal("Bulk supply agreement", "58750.50", Stage.PROPOSAL, priya);
        deal("Telehealth licences", "27500", Stage.PROPOSAL, sofia);
        deal("Annual support renewal", "15000", Stage.WON, maria);
        deal("Route optimisation software", "64000", Stage.WON, emma);
        deal("Data warehouse consulting", "9900", Stage.LOST, noah);
        deal("Seasonal inventory deal", "31000", Stage.LOST, priya);

        note(maria, "Intro call went well. Interested in a pilot for their Denver warehouse.");
        note(maria, "Sent pilot pricing. Follow up next Tuesday.");
        note(daniel, "ERP migration must finish before the Q3 audit. The CFO signs off.");
        note(priya, "Lost the seasonal deal on price. Keep in touch for next year's tender.");
        note(liam, "Freelance designer, referred by Emma Johansson.");
        note(hannah, "Met at a SaaS conference. Wants a demo in January.");

        log.info("Seed data loaded: {} companies, {} contacts, {} deals, {} notes (set crm.seed=false to disable)",
                companyService.findAll().size(), contactService.findAll(null).size(),
                dealService.findAll(null, null).size(), noteService.findAll().size());
    }

    private Long company(String name, String industry, String website) {
        return companyService.create(new CompanyRequest(name, industry, website)).id();
    }

    private Long contact(String firstName, String lastName, String email, String phone, Long companyId) {
        return contactService.create(new ContactRequest(firstName, lastName, email, phone, companyId)).id();
    }

    private void deal(String title, String amount, Stage stage, Long contactId) {
        dealService.create(new DealRequest(title, new BigDecimal(amount), stage, contactId));
    }

    private void note(Long contactId, String body) {
        noteService.create(new NoteRequest(contactId, body));
    }
}
