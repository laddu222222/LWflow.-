package com.example.data.curriculum

import com.example.domain.model.CodeSample
import com.example.domain.model.KeyConcept
import com.example.domain.model.LessonContent
import com.example.domain.model.LessonReviewStatus
import com.example.domain.model.QuestionType
import com.example.domain.model.QuizQuestion
import com.example.domain.model.Section

internal object LessonContentProvider {

  fun buildSection(
    seed: MilestoneSeed,
    sectionIndex: Int,
    sectionTitle: String,
    previousId: String?,
    nextId: String?,
  ): Section {
    val sectionOrder = sectionIndex + 1
    val id = "${seed.categoryId}-${seed.id}-S${sectionOrder.toString().padStart(2, '0')}"
    val isPublished = seed.order <= 10
    val reviewStatus =
      if (isPublished) LessonReviewStatus.PUBLISHED else LessonReviewStatus.OUTLINE_REVIEW_PENDING

    val customLesson = bespokeLessons[id]
    val lesson =
      customLesson ?: buildStructuredLesson(seed, sectionOrder, sectionTitle, isPublished, previousId, nextId)
    val quiz = bespokeQuizzes[id] ?: buildStructuredQuiz(id, seed, sectionTitle)

    return Section(
      id = id,
      milestoneId = seed.id,
      categoryId = seed.categoryId,
      order = sectionOrder,
      title = sectionTitle,
      contentVersion = 1,
      reviewStatus = reviewStatus,
      estimatedMinutes = if (isPublished) 8 else 6,
      lesson = lesson,
      quiz = quiz,
    )
  }

  private fun buildStructuredLesson(
    seed: MilestoneSeed,
    sectionOrder: Int,
    sectionTitle: String,
    isPublished: Boolean,
    previousId: String?,
    nextId: String?,
  ): LessonContent {
    val related = listOfNotNull(previousId, nextId)
    val topicLower = sectionTitle.lowercase()
    val milestoneLower = seed.title.lowercase()

    val intro =
      if (isPublished) {
        "$sectionTitle is step $sectionOrder of ${seed.title}. In this lesson you learn how LWflow applies $topicLower in practical, repeatable workflows."
      } else {
        "$sectionTitle is part of ${seed.title} (${seed.id}). This structured curriculum outline introduces the key goals, sample payload pattern, and practice checkpoint for $topicLower while full editorial review is pending."
      }

    val explanation =
      when (seed.categoryId) {
        "C01", "C02" ->
          "Every LWflow automation is a directed graph of nodes passing structured JSON items from a trigger to one or more actions. Understanding $topicLower helps you keep workflows predictable, readable, and easy to maintain as your workspace grows."
        "C03" ->
          "Triggers define when and how a workflow starts. Whether triggered on a schedule, webhook call, or external app event, configuring $topicLower accurately ensures workflows run only on valid input."
        "C04" ->
          "Nodes communicate by exchanging arrays of JSON items. Mastering $topicLower lets you inspect, reshape, validate, and map fields cleanly so downstream integrations receive the exact types they expect."
        "C05" ->
          "App integrations connect LWflow to external services through authenticated operations and resources. Applying $topicLower ensures reliable data sync with clear error boundaries."
        "C06" ->
          "Control flow nodes and expressions govern which branch executes for each item. With $topicLower, you route edge cases safely without duplicating entire workflows."
        "C07" ->
          "Webhooks, forms, and HTTP Request nodes bridge LWflow with any web service. Designing $topicLower with explicit validation and status codes prevents silent integration failures."
        "C08" ->
          "Production reliability depends on separated credentials, clear execution logs, and structured error workflows. $topicLower strengthens security and observability across runs."
        "C09" ->
          "AI automation pairs language models with deterministic workflow steps, schemas, and human review gates. Applying $topicLower keeps AI outputs grounded, structured, and auditable."
        else ->
          "Professional automation teams treat workflows like maintainable software systems. Applying $topicLower improves reliability, clarity, and long-term performance."
      }

    val sampleCode =
      when (seed.categoryId) {
        "C04", "C07", "C09" ->
          CodeSample(
            language = "json",
            label = "Sample LWflow Item Payload ($sectionTitle)",
            code =
              """
              [
                {
                  "workflowId": "wf_${seed.id.lowercase()}_s${sectionOrder.toString().padStart(2, '0')}",
                  "topic": "$sectionTitle",
                  "status": "ready",
                  "itemCount": 1,
                  "metadata": {
                    "category": "${seed.categoryId}",
                    "milestone": "${seed.id}"
                  }
                }
              ]
              """.trimIndent(),
          )
        "C03" ->
          CodeSample(
            language = "json",
            label = "Trigger Event Envelope",
            code =
              """
              {
                "trigger": "$sectionTitle",
                "timezone": "UTC",
                "active": true,
                "samplePayload": {
                  "event": "workflow.started",
                  "source": "lwflow_scheduler"
                }
              }
              """.trimIndent(),
          )
        "C06" ->
          CodeSample(
            language = "json",
            label = "Branch Routing Rule Example",
            code =
              """
              {
                "rule": "$sectionTitle",
                "condition": "{{ ${'$'}json.priority === 'high' }}",
                "trueBranch": "escalate_alert",
                "falseBranch": "standard_queue"
              }
              """.trimIndent(),
          )
        else ->
          CodeSample(
            language = "json",
            label = "Workflow Step Blueprint",
            code =
              """
              {
                "step": $sectionOrder,
                "section": "$sectionTitle",
                "milestone": "${seed.title}",
                "input": { "recordId": "rec_101", "valid": true },
                "action": "execute_and_verify"
              }
              """.trimIndent(),
          )
      }

    return LessonContent(
      objectives =
        listOf(
          "Define the purpose of $sectionTitle inside $milestoneLower.",
          "Configure and test a minimal workflow step demonstrating $topicLower.",
          "Diagnose common configuration errors before activating the workflow.",
        ),
      introduction = intro,
      explanation = explanation,
      keyConcepts =
        listOf(
          KeyConcept(
            term = sectionTitle,
            definition = "Core capability within ${seed.title} that standardizes how workflow steps handle input, state, and output.",
          ),
          KeyConcept(
            term = "Item Flow",
            definition = "Each node receives a list of structured JSON items, transforms or routes them, and passes the result to connected downstream nodes.",
          ),
        ),
      steps =
        listOf(
          "Open an existing or new workflow in your LWflow workspace and locate the relevant node for $topicLower.",
          "Inspect the incoming sample JSON item so you know the exact field names and types available.",
          "Configure the required parameters for $sectionTitle and leave optional overrides clear and documented.",
          "Run a single test execution and inspect the Output panel before saving or activating.",
        ),
      practicalExample =
        "Suppose a team receives incoming support requests and wants consistent routing. By configuring $sectionTitle within ${seed.title}, each incoming record is verified, formatted, and passed cleanly to the next workflow stage without manual copy-paste.",
      codeSample = sampleCode,
      expectedOutput =
        "A green execution badge on the node with at least one output JSON item containing valid fields and zero schema errors.",
      commonMistakes =
        listOf(
          "Referencing a field name that does not exist in the previous node's output.",
          "Activating a workflow before running a manual test execution with representative sample data.",
        ),
      troubleshootingTips =
        listOf(
          "Open the Execution Output in JSON view to verify exact key casing and data types.",
          "Test the upstream node independently to confirm it emits non-empty items.",
        ),
      practiceTask =
        "Create a two-node sandbox workflow in LWflow that demonstrates $sectionTitle, run it once manually, and verify the resulting output item structure.",
      summary =
        "$sectionTitle equips you to apply $topicLower cleanly inside ${seed.title} while keeping data predictable and testable.",
      relatedSectionIds = related,
    )
  }

  private fun buildStructuredQuiz(
    sectionId: String,
    seed: MilestoneSeed,
    sectionTitle: String,
  ): List<QuizQuestion> =
    listOf(
      QuizQuestion(
        id = "${sectionId}_q1",
        prompt = "What is the recommended practice before activating a workflow that uses $sectionTitle?",
        type = QuestionType.SINGLE_CHOICE,
        options =
          listOf(
            "Run a test execution and inspect the node output structure",
            "Skip testing and deploy directly with empty sample data",
            "Hardcode sensitive credentials inside plain text parameters",
          ),
        correctIndices = setOf(0),
        explanation = "Running a test execution and inspecting node outputs verifies field names, types, and expected behavior before production activation.",
      ),
      QuizQuestion(
        id = "${sectionId}_q2",
        prompt = "True or False: In LWflow, nodes exchange structured JSON items so downstream steps can inspect and map upstream fields.",
        type = QuestionType.TRUE_FALSE,
        options = listOf("True", "False"),
        correctIndices = setOf(0),
        explanation = "Workflow nodes pass structured JSON items along connections so downstream steps can inspect, filter, and map fields cleanly.",
      ),
    )

  private val bespokeLessons: Map<String, LessonContent> =
    mapOf(
      "C01-M01-S01" to
        LessonContent(
          objectives =
            listOf(
              "Define automation in plain, practical terms.",
              "Identify repetitive tasks suited for rule-based execution.",
              "Distinguish simple task automation from multi-step workflows.",
            ),
          introduction =
            "Automation is the practice of letting software perform repeatable, rule-based work automatically instead of doing every click, copy, and check by hand.",
          explanation =
            "Every day, teams repeat predictable steps: copying form responses into a spreadsheet, notifying a colleague when a file arrives, or formatting weekly reports. When rules stay consistent, software can execute those steps faster and without copy-paste fatigue. Good automation does not replace human judgment—it frees people from mechanical busywork so they can focus on decisions that actually require thought.",
          keyConcepts =
            listOf(
              KeyConcept(
                term = "Automation",
                definition = "Using software rules to carry out repetitive tasks consistently with minimal manual intervention.",
              ),
              KeyConcept(
                term = "Rule-Based Step",
                definition = "A clear 'when X happens, do Y' instruction that produces predictable results.",
              ),
            ),
          steps =
            listOf(
              "Write down one repetitive task you perform at least three times a week.",
              "Identify what starts the task (the trigger) and what the finished result looks like.",
              "Check whether the steps follow clear rules rather than subjective guesswork.",
              "List the tools involved (for example: email, spreadsheet, or chat app).",
            ),
          practicalExample =
            "Instead of manually downloading every invoice attachment from email and typing the amount into a tracker sheet, an automated flow watches for new invoices, reads the fields, and appends a clean row automatically.",
          codeSample =
            CodeSample(
              language = "json",
              label = "Automated Task Concept",
              code =
                """
                {
                  "trigger": "new_invoice_received",
                  "steps": ["extract_vendor", "append_spreadsheet_row", "notify_finance"],
                  "manualClicksSaved": 12
                }
                """.trimIndent(),
            ),
          expectedOutput =
            "A clear written task candidate showing a trigger, ordered steps, and a measurable manual time saving.",
          commonMistakes =
            listOf(
              "Trying to automate an unclear or constantly changing process before documenting its steps.",
              "Automating rare one-off tasks that take longer to build than to perform manually.",
            ),
          troubleshootingTips =
            listOf(
              "Start with a 2-step or 3-step task that happens frequently and has consistent inputs.",
              "Verify what happens when an expected field is missing before turning automation on.",
            ),
          practiceTask =
            "List three repetitive tasks from your daily work or study routine and note the trigger and final output for each.",
          summary =
            "Automation turns predictable, repetitive rules into reliable background work while keeping humans in charge of exceptions and judgment.",
          relatedSectionIds = listOf("C01-M01-S02", "C01-M01-S03"),
        ),
      "C01-M01-S02" to
        LessonContent(
          objectives =
            listOf(
              "Understand how workflow automation chains multiple steps across apps.",
              "Recognize triggers, transformations, conditions, and actions.",
            ),
          introduction =
            "Workflow automation connects multiple steps—often across different applications—into one coordinated sequence that runs from start to finish.",
          explanation =
            "While single-step automation performs one isolated action, workflow automation orchestrates an entire chain: a trigger captures an event, a transformation reshapes the data, logic routes special cases, and action nodes update external systems. Passing structured data cleanly from node to node is what makes workflows scalable.",
          keyConcepts =
            listOf(
              KeyConcept(
                term = "Workflow",
                definition = "An ordered graph of connected nodes where the output of one step becomes the input of the next.",
              ),
              KeyConcept(
                term = "Orchestration",
                definition = "Coordinating timing, branching, and data format across multiple apps in one flow.",
              ),
            ),
          steps =
            listOf(
              "Start with the initiating event (trigger).",
              "Map each intermediate data change needed before the final step.",
              "Identify any conditional branches (such as high-priority vs standard requests).",
              "Confirm the final destination system where the workflow completes.",
            ),
          practicalExample =
            "A customer submits a contact form → LWflow validates the email → high-value inquiries alert the sales channel immediately while general inquiries create a support ticket.",
          codeSample =
            CodeSample(
              language = "json",
              label = "Multi-Step Workflow Flow",
              code =
                """
                {
                  "trigger": "form_submitted",
                  "transform": "normalize_email_and_name",
                  "condition": "priority == 'urgent'",
                  "actions": ["create_ticket", "send_confirmation_email"]
                }
                """.trimIndent(),
            ),
          expectedOutput =
            "A mapped multi-step sequence showing how data moves from trigger to conditional action.",
          commonMistakes =
            listOf(
              "Combining unrelated processes into one giant workflow instead of focused flows.",
              "Forgetting to check what happens on the 'false' branch of a condition.",
            ),
          troubleshootingTips =
            listOf(
              "Trace the JSON item at each arrow to confirm downstream steps receive every required field.",
            ),
          practiceTask =
            "Sketch a 4-step workflow for onboarding a new club member or customer, marking the trigger, transform, condition, and action.",
          summary =
            "Workflow automation links triggers, data preparation, logic, and actions into reliable end-to-end processes.",
          relatedSectionIds = listOf("C01-M01-S01", "C01-M01-S03"),
        ),
      "C01-M01-S03" to
        LessonContent(
          objectives =
            listOf(
              "Understand what LWflow teaches and how its visual workflow model works.",
              "Recognize LWflow as an independent automation learning platform.",
            ),
          introduction =
            "LWflow is an independent workflow-automation learning platform built to take learners from zero experience to production-ready automation mastery.",
          explanation =
            "In LWflow, you learn automation concepts step by step using a structured curriculum of 10 categories, 50 milestones, and 500 focused sections. Rather than memorizing scattered tips, you build mental models for triggers, JSON data items, integrations, branching logic, webhooks, error handling, and AI workflows.",
          keyConcepts =
            listOf(
              KeyConcept(
                term = "LWflow Curriculum",
                definition = "A 500-section progressive roadmap organized into 10 categories and 50 milestones.",
              ),
              KeyConcept(
                term = "Node-Based Thinking",
                definition = "Breaking every automation problem into discrete trigger, transform, logic, and action nodes.",
              ),
            ),
          steps =
            listOf(
              "Follow categories C01–C02 first to master workspace navigation and core node concepts.",
              "Practice inspecting JSON data items before jumping into complex branching.",
              "Use bookmarks and personal notes on sections you want to revisit during projects.",
            ),
          practicalExample =
            "A beginner starts in C01 to understand automation concepts, builds a first trigger-to-action flow by M10, and gradually progresses to webhooks (C07) and AI agents (C09).",
          codeSample =
            CodeSample(
              language = "json",
              label = "LWflow Section Identifier Format",
              code =
                """
                {
                  "category": "C01",
                  "milestone": "M01",
                  "section": "S03",
                  "globalId": "C01-M01-S03"
                }
                """.trimIndent(),
            ),
          expectedOutput =
            "Clear orientation to LWflow's learning path and stable ID system.",
          commonMistakes =
            listOf(
              "Skipping data fundamentals (C04) and struggling later with expressions and APIs.",
            ),
          troubleshootingTips =
            listOf(
              "Use the Continue Learning card on the Home dashboard to pick up right where you left off.",
            ),
          practiceTask =
            "Browse the 10 categories in the Learn tab and bookmark one future milestone that aligns with a real problem you want to automate.",
          summary =
            "LWflow provides a structured, progressive path to mastering modern workflow automation.",
          relatedSectionIds = listOf("C01-M01-S02", "C01-M01-S04"),
        ),
    )

  private val bespokeQuizzes: Map<String, List<QuizQuestion>> =
    mapOf(
      "C01-M01-S01" to
        listOf(
          QuizQuestion(
            id = "C01-M01-S01_q1",
            prompt = "Which type of task is the strongest candidate for workflow automation?",
            type = QuestionType.SINGLE_CHOICE,
            options =
              listOf(
                "A repeatable rule-based task performed frequently with consistent inputs",
                "A one-time creative brainstorm with no repeatable structure",
                "A process whose rules change unpredictably every single run",
              ),
            correctIndices = setOf(0),
            explanation = "Frequent, rule-based tasks with consistent inputs deliver the highest reliability and time savings when automated.",
          ),
          QuizQuestion(
            id = "C01-M01-S01_q2",
            prompt = "True or False: Automation works best when you document the trigger and desired output before building.",
            type = QuestionType.TRUE_FALSE,
            options = listOf("True", "False"),
            correctIndices = setOf(0),
            explanation = "Defining the trigger and expected output first prevents unclear workflows and missing fields.",
          ),
        ),
      "C01-M01-S02" to
        listOf(
          QuizQuestion(
            id = "C01-M01-S02_q1",
            prompt = "Which components commonly appear in a multi-step workflow automation?",
            type = QuestionType.MULTI_SELECT,
            options =
              listOf(
                "A Trigger that starts execution",
                "Data transformation or formatting steps",
                "Conditional branching logic",
                "Action nodes that update external apps",
              ),
            correctIndices = setOf(0, 1, 2, 3),
            explanation = "Multi-step workflows coordinate triggers, data transformations, conditional routing, and downstream actions.",
          ),
          QuizQuestion(
            id = "C01-M01-S02_q2",
            prompt = "In a workflow graph, what does the output of one node typically become?",
            type = QuestionType.SINGLE_CHOICE,
            options =
              listOf(
                "The input items passed to the next connected node",
                "Deleted immediately before the next step runs",
                "Converted into a static image file",
              ),
            correctIndices = setOf(0),
            explanation = "Nodes pass structured JSON items along connections so downstream nodes can use the results.",
          ),
        ),
    )
}
