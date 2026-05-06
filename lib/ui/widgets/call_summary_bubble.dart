import 'package:flutter/material.dart';
import 'package:openreef/ui/app_theme.dart';
import 'package:openreef/ui/chat_session_port.dart';
import 'package:openreef/ui/viewmodels/chat_viewmodels.dart';
import 'package:openreef/ui/components/app_components.dart';

class CallSummaryBubble extends StatefulWidget {
  const CallSummaryBubble({
    required this.transcript,
    required this.summary,
    required this.chatSession,
    this.approval,
    super.key,
  });

  final String transcript;
  final String summary;
  final ChatSessionPort chatSession;
  final ApprovalViewModel? approval;

  @override
  State<CallSummaryBubble> createState() => _CallSummaryBubbleState();
}

class _CallSummaryBubbleState extends State<CallSummaryBubble> {
  bool _showTranscript = false;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: AppSpacing.md),
      child: AppCard(
        padding: EdgeInsets.zero,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            // Header
            Container(
              padding: const EdgeInsets.all(AppSpacing.md),
              decoration: BoxDecoration(
                color: theme.colorScheme.primaryContainer.withValues(alpha: 0.3),
                borderRadius: const BorderRadius.vertical(top: Radius.circular(16)),
              ),
              child: Row(
                children: [
                  Container(
                    padding: const EdgeInsets.all(8),
                    decoration: BoxDecoration(
                      color: ReefPalette.coral,
                      shape: BoxShape.circle,
                    ),
                    child: const Icon(Icons.phone_callback, color: Colors.white, size: 20),
                  ),
                  const SizedBox(width: AppSpacing.md),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Call Analysis Complete',
                          style: theme.textTheme.titleMedium?.copyWith(
                            fontWeight: FontWeight.bold,
                          ),
                        ),
                        Text(
                          'Processed via KenjuClaw AI',
                          style: theme.textTheme.labelSmall?.copyWith(
                            color: theme.colorScheme.onSurfaceVariant,
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
            
            // Summary Content
            Padding(
              padding: const EdgeInsets.all(AppSpacing.md),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Summary',
                    style: theme.textTheme.titleSmall?.copyWith(
                      fontWeight: FontWeight.w800,
                      color: ReefPalette.coral,
                    ),
                  ),
                  const SizedBox(height: AppSpacing.xs),
                  Text(
                    widget.summary,
                    style: theme.textTheme.bodyMedium,
                  ),
                  
                  if (widget.approval != null) ...[
                    const SizedBox(height: AppSpacing.md),
                    Text(
                      'Suggested Actions',
                      style: theme.textTheme.titleSmall?.copyWith(
                        fontWeight: FontWeight.w800,
                        color: ReefPalette.coral,
                      ),
                    ),
                    const SizedBox(height: AppSpacing.xs),
                    Wrap(
                      spacing: AppSpacing.sm,
                      runSpacing: AppSpacing.sm,
                      children: [
                        // We can parse specific actions here if needed, 
                        // for now use the approval summary
                        FilterChip(
                          label: Text(widget.approval!.humanSummary),
                          selected: true,
                          onSelected: (_) {},
                          selectedColor: theme.colorScheme.primaryContainer,
                          checkmarkColor: theme.colorScheme.primary,
                        ),
                      ],
                    ),
                  ],
                ],
              ),
            ),

            // Transcript Toggle
            InkWell(
              onTap: () => setState(() => _showTranscript = !_showTranscript),
              child: Container(
                padding: const EdgeInsets.symmetric(horizontal: AppSpacing.md, vertical: AppSpacing.sm),
                decoration: BoxDecoration(
                  border: Border(top: BorderSide(color: theme.colorScheme.outlineVariant.withValues(alpha: 0.3))),
                ),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text(
                      'Full Transcript',
                      style: theme.textTheme.labelLarge,
                    ),
                    Icon(_showTranscript ? Icons.keyboard_arrow_up : Icons.keyboard_arrow_down, size: 20),
                  ],
                ),
              ),
            ),
            
            if (_showTranscript)
              Container(
                padding: const EdgeInsets.all(AppSpacing.md),
                color: theme.colorScheme.surfaceContainerHighest.withValues(alpha: 0.2),
                child: Text(
                  widget.transcript,
                  style: theme.textTheme.bodySmall?.copyWith(
                    fontStyle: FontStyle.italic,
                    color: theme.colorScheme.onSurfaceVariant,
                  ),
                ),
              ),

            // Approval Actions
            if (widget.approval != null)
              Container(
                padding: const EdgeInsets.all(AppSpacing.md),
                decoration: BoxDecoration(
                  border: Border(top: BorderSide(color: theme.colorScheme.outlineVariant.withValues(alpha: 0.3))),
                ),
                child: Row(
                  children: [
                    Expanded(
                      child: AppButton.secondary(
                        onPressed: widget.chatSession.rejectPendingApprovalIfSupported,
                        label: 'Dismiss',
                      ),
                    ),
                    const SizedBox(width: AppSpacing.md),
                    Expanded(
                      child: AppButton.primary(
                        onPressed: widget.chatSession.approvePendingApprovalIfSupported,
                        label: 'Approve Task',
                      ),
                    ),
                  ],
                ),
              ),
          ],
        ),
      ),
    );
  }
}
