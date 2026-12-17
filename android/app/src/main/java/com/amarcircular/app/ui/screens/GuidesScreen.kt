package com.amarcircular.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.amarcircular.app.data.ApiError
import com.amarcircular.app.ui.AppModel
import com.amarcircular.app.ui.LocalSnack
import com.amarcircular.app.ui.Nav
import com.amarcircular.app.ui.fullDate
import kotlinx.coroutines.launch

/** A guide's parts. Paragraph text may hold links written [words](/circular/dept/slug). */
sealed class GBlock {
    data class H2(val text: String) : GBlock()
    data class H3(val text: String) : GBlock()
    data class P(val text: String) : GBlock()
    data class Bullets(val items: List<String>) : GBlock()
    data class Table(val head: List<String>, val rows: List<List<String>>) : GBlock()
}

data class Guide(val slug: String, val title: String, val titleBn: String?, val lead: String, val updated: String, val blocks: List<GBlock>)

private const val B16 = "/circular/brpd/16-2022-master-circular-on-loan-rescheduling-and-restructuring"
private const val CL9 = "/circular/brpd/9-2022-master-circular-on-loan-rescheduling-transfer-of-interest"
private const val B15 = "/circular/brpd/15-2024-master-circular-loan-classification-and-provisioning"
private const val B13 = "/circular/brpd/13-2024-exit-policy-for-recovery-settlement-of-loans"
private const val B7 = "/circular/brpd/7-2025-policy-support-for-restructuring-the-business-and-financial"
private const val CL26 = "/circular/brpd/26-2025-policy-support-for-restructuring-the-business-and-financial"
private const val CL16 = "/circular/brpd/16-2026-policy-support-for-restructuring-the-business-and-financial"
private const val CL23 = "/circular/brpd/23-2026-special-exit-policy-for-recovery-settlement-of-loans"
private const val CL30 = "/circular/brpd/30-2026-policy-support-for-restructuring-the-business-and-financial"
private const val CL39 = "/circular/brpd/39-2026-special-exit-policy-for-recovery-settlement-of-loans"

/** Same guides and words as the website (frontend/app/guides). Update both together. */
val GUIDES = listOf(
    Guide(
        "loan-rescheduling-restructuring-bangladesh", "Loan rescheduling and restructuring rules in Bangladesh", "ঋণ পুনঃতফসিল ও পুনর্গঠন নীতিমালা",
        "How Bangladesh Bank lets banks reschedule defaulted loans and restructure regular ones: BRPD Circular No. 16/2022, the 2025 and 2026 policy support circulars, and the special exit.",
        "2026-12-11",
        listOf(
            GBlock.P("When a borrower cannot repay a bank loan on the agreed schedule, Bangladesh Bank allows the bank to change the schedule in two ways. Rescheduling gives a classified (defaulted) loan a new repayment schedule after the borrower pays a cash down payment. Restructuring gives a regular loan, one that is not yet classified, a longer term."),
            GBlock.P("The main rule book is [BRPD Circular No. 16/2022]($B16), the master circular on loan rescheduling and restructuring, dated 18 July 2022. It replaced the older BRPD Circular No. 15 of 2012 and BRPD Circular No. 06 of 2013. Since 2025, Bangladesh Bank has also run a time-bound policy support scheme with longer terms, and a special exit for bad loans."),
            GBlock.P("Banks classify loans by how overdue they are. Unclassified loans are standard (STD) or special mention (SMA). Classified loans are sub-standard (SS), doubtful (DF) and bad/loss (B/L), the most overdue. The classification rules are in [BRPD Circular No. 15/2024]($B15)."),
            GBlock.H2("Rescheduling under BRPD Circular 16/2022"),
            GBlock.P("Each bank must have its own rescheduling and restructuring policy, approved by its Board. That policy can be stricter than the circular but never softer. Before rescheduling, the bank has to check why the loan became classified and whether the borrower can pay, including what the borrower owes other banks. The credit committee then certifies in writing why the rescheduling is justified."),
            GBlock.P("A classified loan can be rescheduled at most 3 times. A 4th rescheduling is allowed by special consideration to recover a defaulted loan. The Board or Executive Committee approves the 1st and 2nd rescheduling. The 3rd and 4th need the Board itself. Borrowers who diverted the loan money or who default habitually do not get rescheduling: the bank must take legal action instead. Loans created through fraud get none of the circular's facilities."),
            GBlock.H3("Longest term allowed, grace period included (1st and 2nd rescheduling)"),
            GBlock.Table(listOf("Loan type and size", "Maximum term"), listOf(
                listOf("Term loan below Tk 100 crore", "6 years"),
                listOf("Term loan, Tk 100 crore to below Tk 500 crore", "7 years"),
                listOf("Term loan, Tk 500 crore and above", "8 years"),
                listOf("Continuous or demand loan below Tk 50 crore", "5 years"),
                listOf("Continuous or demand loan, Tk 50 crore to below Tk 300 crore", "6 years"),
                listOf("Continuous or demand loan, Tk 300 crore and above", "7 years"),
            )),
            GBlock.P("At the 3rd and 4th rescheduling the maximum term drops by at least 1 year each time. A loan rescheduled for 7 years at the 2nd round can get at most 6 years at the 3rd and 5 years at the 4th. Agricultural and micro loans get at most 3 years at the 1st rescheduling."),
            GBlock.H3("Minimum cash down payment (1st and 2nd rescheduling)"),
            GBlock.Table(listOf("Loan type and size", "Share of overdue instalments", "Share of total outstanding"), listOf(
                listOf("Term loan below Tk 100 crore", "7%", "4.5%"),
                listOf("Term loan, Tk 100 crore to below Tk 500 crore", "6%", "3.5%"),
                listOf("Term loan, Tk 500 crore and above", "5%", "2.5%"),
                listOf("Continuous or demand loan below Tk 50 crore", "None set", "4%"),
                listOf("Continuous or demand loan, Tk 50 crore to below Tk 300 crore", "None set", "3%, at least Tk 2 crore"),
                listOf("Continuous or demand loan, Tk 300 crore and above", "None set", "2.5%, at least Tk 1 crore"),
            )),
            GBlock.P("For term loans the bank works out both amounts and collects at least the lower one. Each of the 3rd and 4th rescheduling needs 1 percentage point more than the previous rate (for example 3.5% at the 2nd, 4.5% at the 3rd and 5.5% at the 4th). The circular bars one flat rate for all borrowers: the rate should follow each borrower's actual cash flow."),
            GBlock.P("Instalments the borrower paid before applying do not count as down payment. A lump sum paid within 90 days after the borrower gives the bank advance notice of rescheduling does count. Once the cash down payment is in, the bank has 3 months to settle the application. If the down payment comes by cheque or pay order, the process starts only after it is encashed."),
            GBlock.H2("Restructuring a regular loan"),
            GBlock.P("A regular (STD or SMA) term loan can be restructured by stretching its remaining term by up to 50%. This is allowed only once in the life of the loan, needs no down payment, and must be approved by the Board or the Executive Committee. It does not apply to term loans created by converting a continuous or demand loan, and a loan that has already been rescheduled cannot be restructured."),
            GBlock.H2("After rescheduling: new loans, income and reporting"),
            GBlock.P("A rescheduled borrower can get a new loan, or a higher limit, only after paying in cash at least 3% of the rescheduled balance (2% for exporters). With that paid and a no-objection from the rescheduling bank, the borrower may also borrow from another bank."),
            GBlock.P("Interest charged on a rescheduled loan cannot be taken to the bank's income until it is actually recovered. [BRPD Circular Letter No. 09/2022]($CL9) repeated this after Bangladesh Bank found banks booking unrecovered interest as income."),
            GBlock.P("Rescheduled loans are reported to the Credit Information Bureau (CIB) as RS-1 to RS-4 for the 1st to 4th rescheduling, or RSIW-1 to RSIW-4 when interest was waived. Each quarter, banks send a statement of rescheduled and restructured loans to the Banking Regulation and Policy Department (BRPD) by the 10th of the following month."),
            GBlock.H2("Policy support for affected borrowers (2025 and 2026)"),
            GBlock.P("[BRPD Circular No. 07/2025]($B7) (16 September 2025) started a time-bound scheme for viable borrowers hurt by causes outside their control, supply chain shocks or exchange rate losses. Loans created through fraud and wilful defaulters are excluded. Bangladesh Bank has changed and extended the scheme several times since:"),
            GBlock.Bullets(listOf(
                "[BRPD Circular Letter No. 26/2025]($CL26) (24 November 2025): loans classified SS, DF or B/L on 30 November 2025 can get special rescheduling for up to 10 years, with up to 2 years' grace. Unclassified term loans can get special restructuring with up to 2 years more than BRPD Circular 16/2022 allows.",
                "[BRPD Circular Letter No. 16/2026]($CL16) (7 May 2026): new applications accepted until 30 June 2026, and banks must settle each one within 3 months.",
                "[BRPD Circular Letter No. 30/2026]($CL30) (31 August 2026): new applications accepted until 30 September 2026, including from borrowers already supported. Loan accounts of Tk 1,000 crore or more can be restructured for up to 15 years with up to 2 years' grace. Banks must take the down payment and settle all applications by 31 December 2026.",
            )),
            GBlock.H2("Exit: settling a bad loan and leaving the bank"),
            GBlock.P("The exit policy lets a borrower settle a classified loan with a down payment and then instalments. The standing rules are in [BRPD Circular No. 13/2024]($B13). Under the policy support scheme, special exit loans are shown as Exit (SMA), at least 20% of the loan must be recovered each year, and the borrower gets no new loans from that bank until the loan is fully repaid."),
            GBlock.P("[BRPD Circular Letter No. 23/2026]($CL23) (29 June 2026) added a one-time special exit for loans classified bad/loss on 30 June 2026. The borrower repays everything in one lump sum, the Board must approve, and banks must give priority to short-term agricultural loans and cottage, micro and small loans. It stays in force until 31 December 2026. [BRPD Circular Letter No. 39/2026]($CL39) (19 November 2026) tells banks to follow those same terms, again with Board approval."),
        ),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuideBar(title: String, go: Nav) = TopAppBar(
    title = { Text(title) },
    navigationIcon = { IconButton(onClick = { go.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
)

@Composable
fun GuidesScreen(go: Nav) {
    Column(Modifier.fillMaxSize()) {
        GuideBar("Guides", go)
        LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(GUIDES, key = { it.slug }) { g ->
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable { go.guide(g.slug) }) {
                    Column(Modifier.padding(16.dp)) {
                        Row { Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(8.dp))
                            Text("Updated " + fullDate(g.updated), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Spacer(Modifier.height(6.dp))
                        Text(g.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(g.lead, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private val LINK = Regex("""\[([^\]]+)]\((/[^)]+)\)""")

@Composable
fun GuideScreen(model: AppModel, go: Nav, slug: String) {
    val g = GUIDES.firstOrNull { it.slug == slug } ?: return
    val scope = rememberCoroutineScope()
    val snack = LocalSnack.current
    val linkColor = MaterialTheme.colorScheme.primary
    // A circular link on the website is "/circular/<dept>/<slug>": find its id, then open it in the app.
    fun open(path: String) = scope.launch {
        try {
            if (path.startsWith("/circular/")) go.circular(model.api.circularAt(path).id)
            else snack.showSnackbar("Opens on the website")
        } catch (e: ApiError) { snack.showSnackbar(e.message ?: "Couldn't open it") }
    }
    fun rich(text: String) = buildAnnotatedString {
        var pos = 0
        LINK.findAll(text).forEach { m ->
            append(text.substring(pos, m.range.first))
            val path = m.groupValues[2]
            withLink(LinkAnnotation.Clickable(path, TextLinkStyles(SpanStyle(color = linkColor, fontWeight = FontWeight.Medium))) { open(path) }) {
                append(m.groupValues[1])
            }
            pos = m.range.last + 1
        }
        append(text.substring(pos))
    }
    Column(Modifier.fillMaxSize()) {
        GuideBar("Guide", go)
        LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
            item {
                Text(g.title, style = MaterialTheme.typography.headlineSmall)
                g.titleBn?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Text("Updated " + fullDate(g.updated), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp))
            }
            items(g.blocks) { b ->
                when (b) {
                    is GBlock.H2 -> Text(b.text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 24.dp))
                    is GBlock.H3 -> Text(b.text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp))
                    is GBlock.P -> Text(rich(b.text), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 10.dp))
                    is GBlock.Bullets -> Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        b.items.forEach { t -> Row { Text("•  "); Text(rich(t), style = MaterialTheme.typography.bodyLarge) } }
                    }
                    is GBlock.Table -> Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        // Phones: each row as a small card, its columns labelled.
                        Column(Modifier.padding(12.dp)) {
                            b.rows.forEachIndexed { i, row ->
                                if (i > 0) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                Text(row[0], style = MaterialTheme.typography.titleSmall)
                                row.drop(1).forEachIndexed { j, cell ->
                                    Text(b.head[j + 1] + ": " + cell, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth().padding(top = 28.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Keep up with new circulars", style = MaterialTheme.typography.titleMedium)
                        Text("Bangladesh Bank changes these rules often. Amar Circular reads every new circular and lists what banks must do and by when.",
                            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}
