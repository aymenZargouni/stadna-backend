package tn.stadna.project.services;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromEmail;

    @Async
    public void sendFantasyGameActivationEmail(String to, String username,
                                               String gameName, String tournamentName,
                                               Double budget) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject("Fantasy Game Now Live: " + gameName);
            helper.setText(buildEmailHtml(username, gameName, tournamentName, budget), true);
            mailSender.send(message);
            log.info("Fantasy game activation email sent to {}", to);
        } catch (MessagingException e) {
            log.error("Failed to send activation email to {}: {}", to, e.getMessage());
        }
    }

    private String buildEmailHtml(String username, String gameName,
                                  String tournamentName, Double budget) {
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>
            <body style="margin:0;padding:0;background-color:#0f172a;font-family:Arial,Helvetica,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="background-color:#0f172a;padding:48px 16px;">
                <tr><td align="center">
                  <table width="600" cellpadding="0" cellspacing="0" style="background-color:#1e293b;border-radius:16px;overflow:hidden;border:1px solid rgba(255,255,255,0.08);max-width:600px;width:100%%;">

                    <!-- Header -->
                    <tr>
                      <td style="background:linear-gradient(135deg,#064e3b 0%%,#0f172a 100%%);padding:40px;text-align:center;border-bottom:1px solid rgba(52,211,153,0.15);">
                        <p style="margin:0 0 16px;font-size:12px;font-weight:700;letter-spacing:4px;color:#34d399;text-transform:uppercase;">Stadna Fantasy</p>
                        <h1 style="margin:0;font-size:30px;font-weight:800;color:#ffffff;line-height:1.2;">A Fantasy Game<br>Just Went Live!</h1>
                      </td>
                    </tr>

                    <!-- Body -->
                    <tr>
                      <td style="padding:40px;">
                        <p style="margin:0 0 8px;font-size:15px;color:#94a3b8;">Hi <strong style="color:#f1f5f9;">%s</strong>,</p>
                        <p style="margin:0 0 32px;font-size:15px;color:#94a3b8;line-height:1.6;">
                          A new fantasy game is now active on Stadna. Build your dream squad, manage your budget wisely, and climb to the top of the leaderboard!
                        </p>

                        <!-- Game Card -->
                        <table width="100%%" cellpadding="0" cellspacing="0"
                          style="background-color:#0f172a;border-radius:12px;border:1px solid rgba(52,211,153,0.25);margin-bottom:32px;">
                          <tr>
                            <td style="padding:28px;">
                              <p style="margin:0 0 6px;font-size:10px;font-weight:700;letter-spacing:3px;color:#34d399;text-transform:uppercase;">Active Now</p>
                              <h2 style="margin:0 0 20px;font-size:22px;font-weight:800;color:#ffffff;">%s</h2>
                              <table width="100%%" cellpadding="0" cellspacing="0">
                                <tr>
                                  <td style="width:50%%;padding-right:12px;">
                                    <p style="margin:0 0 4px;font-size:10px;font-weight:700;letter-spacing:2px;color:#475569;text-transform:uppercase;">Tournament</p>
                                    <p style="margin:0;font-size:14px;font-weight:600;color:#cbd5e1;">%s</p>
                                  </td>
                                  <td style="width:50%%;padding-left:12px;border-left:1px solid rgba(255,255,255,0.06);">
                                    <p style="margin:0 0 4px;font-size:10px;font-weight:700;letter-spacing:2px;color:#475569;text-transform:uppercase;">Starting Budget</p>
                                    <p style="margin:0;font-size:18px;font-weight:800;color:#34d399;">$%.0f</p>
                                  </td>
                                </tr>
                              </table>
                            </td>
                          </tr>
                        </table>

                        <!-- CTA -->
                        <table width="100%%" cellpadding="0" cellspacing="0" style="margin-bottom:32px;">
                          <tr>
                            <td align="center">
                              <a href="http://localhost:4200/games"
                                style="display:inline-block;background-color:#10b981;color:#ffffff;font-size:15px;font-weight:700;padding:15px 40px;border-radius:8px;text-decoration:none;letter-spacing:0.5px;">
                                Build My Squad
                              </a>
                            </td>
                          </tr>
                        </table>

                        <p style="margin:0;font-size:13px;color:#475569;line-height:1.6;text-align:center;">
                          Spots are limited — join before the deadline to compete!
                        </p>
                      </td>
                    </tr>

                    <!-- Footer -->
                    <tr>
                      <td style="padding:24px 40px;border-top:1px solid rgba(255,255,255,0.06);text-align:center;">
                        <p style="margin:0;font-size:12px;color:#334155;">
                          You received this email because you have an account on Stadna.<br>
                          &copy; 2025 Stadna. All rights reserved.
                        </p>
                      </td>
                    </tr>

                  </table>
                </td></tr>
              </table>
            </body>
            </html>
            """.formatted(username, gameName, tournamentName, budget);
    }
}