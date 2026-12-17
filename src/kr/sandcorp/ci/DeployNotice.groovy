package kr.sandcorp.ci

import groovy.json.JsonOutput

/**
 * 배포 끝 알림을 보낼 곳과 본문. Jenkins API 를 부르지 않는다 — 보내기는 vars/sandcorpDeploy.groovy 의 notifyDiscord.
 *
 * 곳마다 따로 보낸다(한쪽 실패가 다른 쪽을 막지 않는다). optional 곳은 Jenkins 에 자격이 없으면 한 줄만 남기고 건너뛴다.
 */
class DeployNotice implements Serializable {

    /** 차례대로 보낸다. 본문은 모두 같다(디스코드 꼴 {"content": …}). */
    static final List<Map> TARGETS = [
        [label: '디스코드', credentialsId: Nodes.DISCORD_CREDENTIALS, optional: false].asImmutable(),
        [label: '둘째 웹훅', credentialsId: Nodes.NOTICE_CREDENTIALS, optional: true, failuresOnly: true].asImmutable(),
    ].asImmutable()

    /**
     * 이 곳에 보낼지. 디스코드는 늘 보낸다. failuresOnly 곳(오류 창구 봇을 깨운다)은 결과가 SUCCESS 가 아니거나
     * 자동 롤백했으면 보내고, SUCCESS 면 바로 앞 빌드가 SUCCESS 가 아닐 때(실패 뒤 복구 한 통)만 보낸다. 앞 빌드가 없으면 보내지 않는다.
     */
    static boolean shouldSend(Map target, String result, String previousResult, boolean rolledBack) {
        if (!target.failuresOnly) { return true }
        if (rolledBack || result != 'SUCCESS') { return true }
        return previousResult != null && previousResult != 'SUCCESS'
    }

    static String payload(String text) {
        return JsonOutput.toJson([content: text])
    }

    /** optional 곳의 자격이 없을 때 콘솔에 남기는 한 줄. 웹훅 주소는 담지 않는다. */
    static String skipLine(Map target, String why) {
        return "알림 건너뜀 — ${target.label}: 자격 ${target.credentialsId} 를 쓸 수 없음(${why}). 배포 결과는 그대로".toString()
    }
}
