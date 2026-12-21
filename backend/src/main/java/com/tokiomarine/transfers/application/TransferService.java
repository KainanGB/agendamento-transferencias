package com.tokiomarine.transfers.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tokiomarine.transfers.domain.FeeCalculator;
import com.tokiomarine.transfers.domain.InvalidTransferException;
import com.tokiomarine.transfers.domain.Transfer;
import com.tokiomarine.transfers.domain.TransferScheduledEvent;
import com.tokiomarine.transfers.infrastructure.TransferRepository;

@Service
public class TransferService {

    private final TransferRepository repository;
    private final FeeCalculator feeCalculator;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public TransferService(TransferRepository repository, FeeCalculator feeCalculator, Clock clock,
                           ApplicationEventPublisher events) {
        this.repository = repository;
        this.feeCalculator = feeCalculator;
        this.clock = clock;
        this.events = events;
    }

    @Transactional
    public Transfer schedule(ScheduleTransferCommand command) {
        if (command.getSourceAccount().equals(command.getDestinationAccount())) {
            throw new InvalidTransferException("A conta de destino deve ser diferente da conta de origem.");
        }
        LocalDate today = LocalDate.now(clock);
        BigDecimal fee = feeCalculator.calculate(command.getAmount(), today, command.getTransferDate());

        Transfer transfer = new Transfer(
                command.getSourceAccount(),
                command.getDestinationAccount(),
                command.getAmount(),
                fee,
                command.getTransferDate(),
                today);
        Transfer saved = repository.save(transfer);
        // Evento interno: quem publica no RabbitMQ só age depois do commit (ver messaging).
        events.publishEvent(TransferScheduledEvent.of(saved));
        return saved;
    }

    public BigDecimal previewFee(BigDecimal amount, LocalDate transferDate) {
        return feeCalculator.calculate(amount, LocalDate.now(clock), transferDate);
    }

    @Transactional(readOnly = true)
    public List<Transfer> listAll() {
        return repository.findAllByOrderBySchedulingDateDescIdDesc();
    }
}
