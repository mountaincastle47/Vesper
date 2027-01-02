use discord_rich_presence::{activity, DiscordIpc, DiscordIpcClient};
use std::sync::mpsc::{self, Sender};

const DEFAULT_DISCORD_APP_ID: &str = "1211386097723936788";

enum DiscordCmd {
    SetActivity {
        details: String,
        state: String,
        start_ts: Option<i64>,
        end_ts: Option<i64>,
    },
    Clear,
    SetEnabled(bool),
}

pub struct DiscordState {
    tx: Sender<DiscordCmd>,
}

impl DiscordState {
    pub fn new() -> Self {
        let (tx, rx) = mpsc::channel::<DiscordCmd>();
        std::thread::Builder::new()
            .name("vesper-discord-rpc".into())
            .spawn(move || {
                let mut client: Option<DiscordIpcClient> = None;
                let mut enabled = true;

                while let Ok(cmd) = rx.recv() {
                    match cmd {
                        DiscordCmd::SetEnabled(next) => {
                            enabled = next;
                            if !enabled {
                                if let Some(mut c) = client.take() {
                                    let _ = c.close();
                                }
                            }
                        }
                        DiscordCmd::Clear => {
                            if let Some(c) = client.as_mut() {
                                let _ = c.clear_activity();
                            }
                        }
                        DiscordCmd::SetActivity {
                            details,
                            state,
                            start_ts,
                            end_ts,
                        } => {
                            if !enabled {
                                continue;
                            }
                            if client.is_none() {
                                if let Ok(mut c) = DiscordIpcClient::new(DEFAULT_DISCORD_APP_ID) {
                                    if c.connect().is_ok() {
                                        client = Some(c);
                                    }
                                }
                            }
                            if let Some(c) = client.as_mut() {
                                let mut act = activity::Activity::new()
                                    .details(&details)
                                    .state(&state)
                                    .assets(
                                        activity::Assets::new()
                                            .large_image("Vesper")
                                            .large_text("Vesper for Windows"),
                                    );
                                if let (Some(s), Some(e)) = (start_ts, end_ts) {
                                    act = act.timestamps(activity::Timestamps::new().start(s).end(e));
                                } else if let Some(s) = start_ts {
                                    act = act.timestamps(activity::Timestamps::new().start(s));
                                }
                                if c.set_activity(act).is_err() {
                                    client = None;
                                }
                            }
                        }
                    }
                }
            })
            .ok();
        Self { tx }
    }

    pub fn set_activity(
        &self,
        details: &str,
        state: &str,
        start_ts: Option<i64>,
        end_ts: Option<i64>,
    ) {
        let _ = self.tx.send(DiscordCmd::SetActivity {
            details: details.to_string(),
            state: state.to_string(),
            start_ts,
            end_ts,
        });
    }

    pub fn clear(&self) {
        let _ = self.tx.send(DiscordCmd::Clear);
    }

    pub fn set_enabled(&self, enabled: bool) {
        let _ = self.tx.send(DiscordCmd::SetEnabled(enabled));
    }
}

#[tauri::command]
pub fn discord_set_activity(
    discord: tauri::State<'_, DiscordState>,
    details: String,
    state: String,
    start_ts: Option<i64>,
    end_ts: Option<i64>,
) {
    discord.set_activity(&details, &state, start_ts, end_ts);
}

#[tauri::command]
pub fn discord_clear(discord: tauri::State<'_, DiscordState>) {
    discord.clear();
}

#[tauri::command]
pub fn discord_set_enabled(discord: tauri::State<'_, DiscordState>, enabled: bool) {
    discord.set_enabled(enabled);
}
